
pipeline {
    agent any

    environment {
        IMAGE_NAME = 'reactjs-basic-pipeline'
        CONTAINER_NAME = 'reactjs-basic-pipeline'
        PROJECT_DIR = '05_MAO_PISETH_PVH_WEB_MINI_PROJECT'
    }

    stages {
        stage('Clean Workspace') {
            steps {
                deleteDir()
            }
        }

        stage('Clone Code') {
            steps {
                sh '''
                    git clone https://github.com/PisethMao/05_MAO_PISETH_PVH_WEB_MINI_PROJECT.git
                '''
            }
        }

        stage('Build') {
            steps {
                sh '''
                    docker build -t $IMAGE_NAME ./$PROJECT_DIR
                '''
            }
        }

        stage('Deploy') {
            steps {
                sh '''
                    docker rm -f $CONTAINER_NAME || true
                    docker run -d \
                      -p 3000:3000 \
                      --name $CONTAINER_NAME \
                      $IMAGE_NAME
                '''
            }
        }
    }
}