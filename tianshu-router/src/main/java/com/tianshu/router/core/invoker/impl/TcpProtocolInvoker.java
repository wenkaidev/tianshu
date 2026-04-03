package com.tianshu.router.core.invoker.impl;

import com.tianshu.common.enums.ProtocolTypeEnum;
import com.tianshu.common.model.PhysicalApiConfig;
import com.tianshu.router.core.context.TianShuContext;
import com.tianshu.router.core.invoker.AbstractProtocolInvoker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.Charset;

/**
 * 天枢 - TCP 协议外呼执行器 (金融/银联专供版)
 * 核心特性：处理 TCP 粘包/半包、动态字符集转换(GBK/UTF-8)、长度域封包与拆包
 */
@Slf4j
@Component
public class TcpProtocolInvoker extends AbstractProtocolInvoker {

    @Override
    public String supportProtocol() {
        return ProtocolTypeEnum.TCP.getCode();
    }

    @Override
    public String formatTargetInfo(PhysicalApiConfig physicalApi) {
        // 利用你新增的数据库字段！
        return ProtocolTypeEnum.TCP.getCode() + " " + physicalApi.getTargetIp() + ":" + physicalApi.getTargetPort();
    }

    @Override
    protected String doInvoke(TianShuContext context, PhysicalApiConfig physicalApi, String reqBody, int timeout) throws Exception {

        // 1. 提取 TCP 专属配置
        String targetIp = physicalApi.getTargetIp();
        Integer targetPort = physicalApi.getTargetPort();

        // 字符集
        String charsetName = physicalApi.getTcpCharset() != null ? physicalApi.getTcpCharset() : "UTF-8";
        Charset charset = Charset.forName(charsetName);

        // 长度域字节数：通常是 2(Short) 或 4(Integer)
        int lengthFieldBytes = physicalApi.getTcpLengthFieldLength() != null ? physicalApi.getTcpLengthFieldLength() : 4;

        // 长度计算方式补偿：比如长度是否包含 Header 自身的长度
        String calcType = physicalApi.getTcpLengthCalcType();

        if (targetIp == null || targetPort == null) {
            throw new IllegalArgumentException("TCP 路由配置缺失 target_ip 或 target_port");
        }

        // ==========================================
        // 发起 TCP短连接 (短连接是金融老系统的标配)
        // ==========================================
        try (Socket socket = new Socket()) {

            // a. 建立连接超时 (比如 3000ms 连不上直接抛异常)
            socket.connect(new InetSocketAddress(targetIp, targetPort), timeout);

            // b. 设置读取(响应)超时时间，防止网关线程被下游死锁！
            socket.setSoTimeout(physicalApi.getReadTimeoutMs());

            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            DataInputStream in = new DataInputStream(socket.getInputStream());

            // ==========================================
            // 封包发送 (Encode): Length + Payload
            // ==========================================
            // 1. 将字符串转为目标字符集的字节数组
            byte[] payloadBytes = (reqBody == null ? "" : reqBody).getBytes(charset);

            // 2. 计算报文长度
            int packetLength = calculateLength(payloadBytes.length, lengthFieldBytes, calcType);

            // 3. 严格按字节数写入长度头 (大端序 Big-Endian)
            if (lengthFieldBytes == 2) {
                out.writeShort(packetLength);
            } else if (lengthFieldBytes == 4) {
                out.writeInt(packetLength);
            } else {
                throw new UnsupportedOperationException("不支持的 TCP 长度域字节数: " + lengthFieldBytes);
            }

            // 4. 写入实际业务报文体并刷新缓冲区
            out.write(payloadBytes);
            out.flush();

            // ==========================================
            // 🌟 拆包读取 (Decode): 读取响应 Length + Payload
            // ==========================================
            // 1. 阻塞读取长度头 (如果下游没返回，这里会抛 SocketTimeoutException)
            int respPacketLength = 0;
            if (lengthFieldBytes == 2) {
                respPacketLength = in.readUnsignedShort();
            } else if (lengthFieldBytes == 4) {
                respPacketLength = in.readInt();
            }

            // 2. 根据补偿机制，计算出纯业务 Payload 的真实长度
            int respPayloadLength = resolvePayloadLength(respPacketLength, lengthFieldBytes, calcType);
            if (respPayloadLength <= 0 || respPayloadLength > 10 * 1024 * 1024) { // 限制最大 10MB 防 OOM
                throw new IllegalStateException("读取到异常的 TCP 响应长度: " + respPacketLength);
            }

            // 3. 🌟 完美处理“半包”：必须 readFully 保证把指定的字节数读完
            byte[] respPayloadBytes = new byte[respPayloadLength];
            in.readFully(respPayloadBytes);

            // 4. 将底层的字节数组按指定字符集转回 String，交给网关后置过滤器！
            return new String(respPayloadBytes, charset);
        }
    }

    /**
     * 计算发送时的封包长度
     * 策略模式：根据 calcType 决定长度到底代表什么
     */
    private int calculateLength(int payloadLength, int lengthFieldBytes, String calcType) {
        if ("INCLUDE_HEADER".equalsIgnoreCase(calcType)) {
            // 长度 = 报文体长度 + 长度头自身的字节数
            return payloadLength + lengthFieldBytes;
        }
        // 默认："PAYLOAD_ONLY"，长度头仅代表报文体的长度
        return payloadLength;
    }

    /**
     * 计算接收时的真实载荷长度
     */
    private int resolvePayloadLength(int packetLength, int lengthFieldBytes, String calcType) {
        if ("INCLUDE_HEADER".equalsIgnoreCase(calcType)) {
            // 载荷长度 = 总长度 - 长度头自身的字节数
            return packetLength - lengthFieldBytes;
        }
        return packetLength;
    }
}