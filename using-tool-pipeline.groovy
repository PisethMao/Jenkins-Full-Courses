pipeline {
    agent any

    parameters {
        booleanParam(
            name: 'READY_FOR_TEST',
            defaultValue: true,
            description: 'Install dependencies and run Jest tests before deployment'
        )
    }

    environment {
        IMAGE_NAME = 'reactjs-basic-pipeline'
        CONTAINER_NAME = 'reactjs-basic-pipeline'
        PROJECT_DIR = '05_MAO_PISETH_PVH_WEB_MINI_PROJECT'
    }

    tools {
        nodejs 'node-v26'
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
                    git clone --branch master \
                        https://github.com/PisethMao/05_MAO_PISETH_PVH_WEB_MINI_PROJECT.git
                '''
            }
        }

        stage('Install Dependencies') {
            when {
                expression {
                    return params.READY_FOR_TEST
                }
            }
            steps {
                dir("${PROJECT_DIR}") {
                    sh '''
                        node --version
                        npm --version
                        npm ci
                    '''
                }
            }
        }

        stage('Unit Tests') {
            when {
                expression {
                    return params.READY_FOR_TEST
                }
            }
            steps {
                dir("${PROJECT_DIR}") {
                    sh '''
                        npm test -- --ci --runInBand
                    '''
                }
            }
        }

        stage('Build Docker Image') {
            steps {
                sh '''
                    docker build \
                        -t "$IMAGE_NAME" \
                        "./$PROJECT_DIR"
                '''
            }
        }

        stage('Deploy') {
            steps {
                sh '''
                    docker rm -f "$CONTAINER_NAME" || true

                    docker run -d \
                        --restart unless-stopped \
                        -p 3000:3000 \
                        --name "$CONTAINER_NAME" \
                        "$IMAGE_NAME"
                '''
            }
        }
    }

    post {
        success {
            echo 'Pipeline completed successfully!'
        }

        failure {
            echo 'Pipeline failed! Check Jenkins console logs.'
        }
    }
}