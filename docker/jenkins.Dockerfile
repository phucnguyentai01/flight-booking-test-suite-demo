FROM jenkins/jenkins:lts-jdk17

USER root

# Install Docker CLI and Python 3 inside Jenkins container
RUN apt-get update && \
    apt-get install -y docker.io python3 && \
    rm -rf /var/lib/apt/lists/*

# Note: Running as root for local development to access Docker socket
# For production, use proper user/group permissions setup
# Keep as root user to avoid Docker socket permission issues


