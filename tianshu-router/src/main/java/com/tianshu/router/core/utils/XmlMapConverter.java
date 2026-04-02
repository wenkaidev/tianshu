package com.tianshu.router.core.utils;

import lombok.extern.slf4j.Slf4j;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * 天枢 - 高性能且安全的 XML 与 Map 转换工具
 * 核心特性：零外部依赖、彻底免疫 XXE 注入攻击、完美兼容 CDATA
 */
@Slf4j
public class XmlMapConverter {

    /**
     * 将 XML 字符串转换为 Map
     */
    public static Map<String, Object> xmlToMap(String xmlStr) {
        if (xmlStr == null || xmlStr.trim().isEmpty()) {
            return new HashMap<>();
        }

        try {
            // 1.防御底线：配置绝对安全的解析工厂
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();

            // [防御防线 1] 彻底禁用 DTD (Document Type Definition)，免疫绝大多数 XXE 攻击
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            // [防御防线 2] 禁用外部普通实体
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            // [防御防线 3] 禁用外部参数实体
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            // [防御防线 4] 禁用外部 DTD
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            // [防御防线 5] 开启 XMLConstants 安全处理
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            // 忽略注释，提升解析速度
            factory.setIgnoringComments(true);

            DocumentBuilder builder = factory.newDocumentBuilder();

            // 2. 将字符串转换为流进行解析 (指定 UTF-8 防止中文乱码)
            try (InputStream is = new ByteArrayInputStream(xmlStr.getBytes("UTF-8"))) {
                Document document = builder.parse(is);
                document.getDocumentElement().normalize();

                // 3. 递归解析根节点
                Node rootNode = document.getDocumentElement();
                Map<String, Object> resultMap = new HashMap<>();

                // 通常最外层是 <xml>...</xml>，我们直接取它的子节点塞进 Map
                resultMap.put(rootNode.getNodeName(), parseNode(rootNode));

                // 💡 针对微信支付等扁平 XML 的优化：如果根节点叫 xml，直接返回其内部的 Map
                Object rootContent = resultMap.get(rootNode.getNodeName());
                if (rootContent instanceof Map && "xml".equalsIgnoreCase(rootNode.getNodeName())) {
                    return (Map<String, Object>) rootContent;
                }

                return resultMap;
            }
        } catch (Exception e) {
            log.error("[Xml Converter] XML 转换为 Map 失败! 涉事 XML 截取: {}",
                    xmlStr.substring(0, Math.min(xmlStr.length(), 50)), e);
            throw new RuntimeException("XML 解析异常: " + e.getMessage());
        }
    }

    /**
     * 🧠 核心递归解析引擎
     */
    private static Object parseNode(Node node) {
        Map<String, Object> map = new HashMap<>();
        StringBuilder textContent = new StringBuilder();
        boolean hasElementChildren = false;

        NodeList children = node.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            short nodeType = child.getNodeType();

            // 场景 A：遇到了子标签 (如 <appid>xxx</appid> 中的 appid)
            if (nodeType == Node.ELEMENT_NODE) {
                hasElementChildren = true;
                String childName = child.getNodeName();
                Object childContent = parseNode(child);

                // 💡 高阶处理：如果 XML 中存在同名兄弟节点，自动转为 List (如 多个 <item> 标签)
                if (map.containsKey(childName)) {
                    Object existingValue = map.get(childName);
                    if (existingValue instanceof java.util.List) {
                        ((java.util.List<Object>) existingValue).add(childContent);
                    } else {
                        java.util.List<Object> list = new java.util.ArrayList<>();
                        list.add(existingValue);
                        list.add(childContent);
                        map.put(childName, list);
                    }
                } else {
                    map.put(childName, childContent);
                }
            }
            // 场景 B：遇到了纯文本或 CDATA 块 (如 <![CDATA[SUCCESS]]>)
            else if (nodeType == Node.TEXT_NODE || nodeType == Node.CDATA_SECTION_NODE) {
                String value = child.getNodeValue();
                if (value != null && !value.trim().isEmpty()) {
                    textContent.append(value.trim());
                }
            }
        }

        // 如果该节点包含子标签，说明它是一个对象，返回 Map
        if (hasElementChildren) {
            return map;
        }
        // 否则，它就是一个叶子节点，直接返回它的文本内容
        else {
            return textContent.toString();
        }
    }
}