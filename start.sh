#!/bin/bash

echo "=========================="
echo "    正在一键启动前后端项目    "
echo "==========================="

# 1.启动后端（Spring Boot）
# 注意：在Git Bash中，Windows盘符可以写成/d/your_project/backend 的形式

echo "正在启动后端（Spring Boot）"
cd /d/project/MyWebsite/backend/demo
./mvnw.cmd spring-boot:run &

# 2.启动前端（Node.js）
echo "正在启动前端（Node.js）..."
cd /d/Project/MyWebsite/frontend
npm run dev &

echo "启动指令已全部发送"

# 保持脚本等待，让后台进程保持运行
wait