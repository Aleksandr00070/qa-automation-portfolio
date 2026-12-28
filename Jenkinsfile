pipeline {
    agent any
    tools {
        jdk 'JDK 21'
        maven 'Maven 3.9'
    }
    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }
        stage('API, unit, SQL and UI tests') {
            steps {
                dir('api-tests') {
                    sh 'mvn -B test'
                }
            }
        }
    }
    post {
        always {
            junit 'api-tests/target/surefire-reports/*.xml'
        }
    }
}
