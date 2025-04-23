#!/bin/bash

mvn package && java -jar target/md-to-epub.jar server config.yml
