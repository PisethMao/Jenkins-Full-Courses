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
                        url: 'https://github.com/PisethMao/Data-Fetching-in-Next.JS.git'
                }
            }
        }
        stage('Check Code Quality With SonarQube') {
            environment {
                scannerHome = tool 'sonar-scanner'
            }
            steps{
                withSonarQubeEnv(credentialsId: 'SONARQUBE_TOKEN', installationName: 'sonar-scanner') {
                    script{
                        def projectKey = 'data-fetching-with-nextjs' 
                        def projectName = 'Data Fetching in Next.JS'
                        def projectVersion = '1.0.0' 
                        sh """
                            ${scannerHome}/bin/sonar-scanner \
                            -Dsonar.projectKey=${projectKey} \
                            -Dsonar.projectName="${projectName}" \
                            -Dsonar.projectVersion=${projectVersion} \
                        """   
                    }
                }
            }
        }
        stage('Wait for SonarQube Quality Gate') {
            steps {
                script {
                    def qg = waitForQualityGate()
                    if (qg.status != 'OK') {
                        error "Pipeline aborted due to quality gate failure: ${qg.status}"
                    }else {
                        echo "Quality gate passed: ${qg.status}"
                    }
                }
            }
        }
        stage('Build') {
            when {
                expression {
                    false
                }
            }
            steps {
                dir("${PROJECT_DIR}") {
                    sh 'docker build -t ${FULL_IMAGE_NAME} .'
                }
            }
        }
        stage('Push Image') {
            when {
                expression {
                    false
                }
            }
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
            when {
                expression {
                    false
                }
            }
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