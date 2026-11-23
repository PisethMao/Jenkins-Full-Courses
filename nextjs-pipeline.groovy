pipeline {
    agent any

    environment {
        READY_FOR_TEST = true
        IMAGE_NAME = 'nextjs-app'
        CONTAINER_NAME = 'nextjs-app'
        PROJECT_DIR = 'Next.JS-Data-Fetching'
        VERSION = "1.0.${env.BUILD_NUMBER}"
        FULL_IMAGE_NAME = "${IMAGE_NAME}:${VERSION}"
    }

    stages {
        stage('Clean Workspace') {
            steps {
                deleteDir()
            }
        }
        stage('Checkout') {
            steps {
                dir("${PROJECT_DIR}") {
                    git branch: 'master',
                        url: 'https://github.com/PisethMao/Next.JS-Data-Fetching.git'
                }
            }
        }
        stage('Build') {
            steps {
                dir("${PROJECT_DIR}") {
                    sh 'docker build -t ${FULL_IMAGE_NAME} .'
                }
            }
        }
        stage('Push Image') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'DH_CREDENTIAL', usernameVariable: 'DOCKER_USERNAME', passwordVariable: 'DOCKER_PASSWORD')]) {
                    sh '''
                        echo $DOCKER_PASSWORD | docker login -u $DOCKER_USERNAME --password-stdin
                        docker tag ${FULL_IMAGE_NAME} $DOCKER_USERNAME/${FULL_IMAGE_NAME}
                        docker push $DOCKER_USERNAME/${FULL_IMAGE_NAME}
                    '''
                }
            }
        }
        stage('Deploy') {
            steps {
                sh '''
                    docker rm -f ${CONTAINER_NAME} || true
                    docker run -d -p 3001:3000 --name ${CONTAINER_NAME} ${FULL_IMAGE_NAME}
                '''
            }
        }
        stage('Test') {
            when {
                expression {
                    return params.READY_FOR_TEST
                }
            }

            steps {
                sh '''
                    echo "Running Next.js smoke tests..."

                    # Wait for the application to become ready
                    for i in $(seq 1 20); do
                        if curl -fsS http://127.0.0.1:3001/ -o /dev/null; then
                            break
                        fi
                        sleep 3
                    done

                    # Test Home Page
                    curl -fsS http://127.0.0.1:3001/ -o /dev/null
                    echo "PASS: Home page"

                    # Test Blog Page
                    curl -fsS http://127.0.0.1:3001/blog -o /dev/null
                    echo "PASS: Blog page"

                    echo "All smoke tests passed!"
                '''
            }
        }
    }
}