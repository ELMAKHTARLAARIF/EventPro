
#!/bin/bash

set -e

# EC2 configuration
EC2_USER="ubuntu"
EC2_HOST="ec2-13-53-125-172.eu-north-1.compute.amazonaws.com"
KEY_PATH="$HOME/Projects/EventPro/eventpro-key.pem"
JAR_NAME="EventPro-0.0.1-SNAPSHOT.jar"

echo "Building application..."

./gradlew clean build

echo "Uploading JAR to EC2..."

scp -i "$KEY_PATH" \
    "build/libs/$JAR_NAME" \
    "$EC2_USER@$EC2_HOST:/home/ubuntu/$JAR_NAME"

echo "Restarting application..."

ssh -i "$KEY_PATH" "$EC2_USER@$EC2_HOST" \
    "sudo systemctl restart eventpro && sudo systemctl is-active eventpro"

echo "Deployment completed!"
