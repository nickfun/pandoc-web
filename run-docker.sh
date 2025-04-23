#!/bin/bash

docker build -t md-to-epub . && docker run -p 8080:8080 md-to-epub
