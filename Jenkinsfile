pipeline {
    agent any

    options {
        skipDefaultCheckout()
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Vérification Maven') {
            steps {
                script {
                    if (isUnix()) {
                        sh 'mvn -B clean verify -DskipITs'
                    } else {
                        bat 'mvn -B clean verify -DskipITs'
                    }
                }
            }
            post {
                always {
                    // Chantier 01 : rapports unitaires (Surefire) et PostgreSQL (Failsafe)
                    junit testResults: 'target/surefire-reports/TEST-*.xml, target/failsafe-reports/TEST-*.xml',
                          allowEmptyResults: true
                }
            }
        }
    }
}