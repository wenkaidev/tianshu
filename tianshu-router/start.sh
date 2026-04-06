#!/bin/bash

# ============================================
# TianShu Router 服务管理脚本
# ============================================

# 应用名称
APP_NAME="tianshu-router"

# JAR 包路径（根据实际情况修改）
JAR_PATH="/apps/tianshu-router/tianshu-router-1.0.0-SNAPSHOT.jar"

# 日志目录
LOG_DIR="/apps/logs/tianshu-router"

# PID 文件路径
PID_FILE="/var/run/${APP_NAME}.pid"

# JVM 参数
JVM_OPTS="-Xms256m -Xmx256m -XX:+UseG1GC -XX:MaxGCPauseMillis=200"

# Spring Boot 参数
SPRING_OPTS="--server.port=8081"

# 检查是否以 root 运行
check_root() {
    if [ "$(id -u)" = "0" ]; then
        echo "警告: 不建议以 root 用户运行此脚本"
    fi
}

# 获取进程 PID
get_pid() {
    if [ -f "$PID_FILE" ]; then
        local pid=$(cat "$PID_FILE")
        if ps -p "$pid" > /dev/null 2>&1; then
            echo "$pid"
            return 0
        else
            rm -f "$PID_FILE"
        fi
    fi
    
    # 通过进程名查找
    local pid=$(ps aux | grep "$JAR_PATH" | grep -v grep | awk '{print $2}')
    if [ -n "$pid" ]; then
        echo "$pid"
        return 0
    fi
    
    echo ""
    return 1
}

# 检查服务状态
status() {
    local pid=$(get_pid)
    if [ -n "$pid" ]; then
        echo "${APP_NAME} 正在运行 (PID: $pid)"
        return 0
    else
        echo "${APP_NAME} 未运行"
        return 1
    fi
}

# 启动服务
start() {
    local pid=$(get_pid)
    if [ -n "$pid" ]; then
        echo "${APP_NAME} 已在运行 (PID: $pid)"
        return 1
    fi
    
    echo "正在启动 ${APP_NAME}..."
    
    # 创建日志目录
    mkdir -p "$LOG_DIR"
    mkdir -p "$(dirname "$PID_FILE")"
    
    # 后台启动
    nohup java $JVM_OPTS -jar "$JAR_PATH" $SPRING_OPTS \
        > "$LOG_DIR/console.out" 2>&1 &
    
    local new_pid=$!
    echo "$new_pid" > "$PID_FILE"
    
    # 等待启动
    echo "等待服务启动..."
    sleep 3
    
    # 检查是否启动成功
    if ps -p "$new_pid" > /dev/null 2>&1; then
        echo "${APP_NAME} 启动成功 (PID: $new_pid)"
        echo "日志文件: $LOG_DIR"
        return 0
    else
        echo "${APP_NAME} 启动失败，请查看日志: $LOG_DIR/console.out"
        rm -f "$PID_FILE"
        return 1
    fi
}

# 停止服务
stop() {
    local pid=$(get_pid)
    if [ -z "$pid" ]; then
        echo "${APP_NAME} 未运行"
        return 1
    fi
    
    echo "正在停止 ${APP_NAME} (PID: $pid)..."
    
    # 优雅关闭
    kill "$pid"
    
    # 等待进程结束（最多等待 60 秒）
    local count=0
    while ps -p "$pid" > /dev/null 2>&1; do
        if [ $count -ge 60 ]; then
            echo "优雅关闭超时，强制终止进程..."
            kill -9 "$pid"
            break
        fi
        sleep 1
        count=$((count + 1))
    done
    
    rm -f "$PID_FILE"
    echo "${APP_NAME} 已停止"
    return 0
}

# 重启服务
restart() {
    echo "正在重启 ${APP_NAME}..."
    stop
    sleep 2
    start
}

# 查看日志
logs() {
    local log_file="$LOG_DIR/tianshu-router.log"
    if [ -f "$log_file" ]; then
        tail -f "$log_file"
    else
        echo "日志文件不存在: $log_file"
        return 1
    fi
}

# 查看错误日志
error_logs() {
    local log_file="$LOG_DIR/tianshu-router-error.log"
    if [ -f "$log_file" ]; then
        tail -f "$log_file"
    else
        echo "错误日志文件不存在: $log_file"
        return 1
    fi
}

# 显示帮助信息
help() {
    echo "用法: $0 {start|stop|restart|status|logs|error-logs}"
    echo ""
    echo "命令说明:"
    echo "  start       启动服务"
    echo "  stop        停止服务"
    echo "  restart     重启服务"
    echo "  status      查看服务状态"
    echo "  logs        查看实时日志 (INFO)"
    echo "  error-logs  查看实时错误日志 (ERROR)"
    echo ""
    echo "配置信息:"
    echo "  JAR 路径:   $JAR_PATH"
    echo "  日志目录:   $LOG_DIR"
    echo "  PID 文件:   $PID_FILE"
}

# ============================================
# 主程序
# ============================================

case "$1" in
    start)
        check_root
        start
        ;;
    stop)
        check_root
        stop
        ;;
    restart)
        check_root
        restart
        ;;
    status)
        status
        ;;
    logs)
        logs
        ;;
    error-logs)
        error_logs
        ;;
    *)
        help
        exit 1
        ;;
esac

exit $?
