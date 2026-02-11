#!/bin/bash
set -e

mvn package && java \
  -Xms256m \
  -Xmx256m \
  -XX:+UseG1GC \
  -XX:+ExitOnOutOfMemoryError \
  -Djava.security.egd=file:/dev/urandom \
  -jar target/md-to-epub.jar server config.yml
