run:
	./run-maven.sh

docker:
	./run-docker.sh

deploy:
	caprover deploy -d 

format:
	mvn spotless:applywhat