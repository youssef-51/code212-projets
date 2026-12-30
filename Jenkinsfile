pipeline {
    agent any

    options {
        skipDefaultCheckout()
    }

    stages {
        stage('Checkout') {
            steps {
                script {
                    def vars = checkout scm
                    env.GIT_COMMIT = vars.GIT_COMMIT
                }
            }
        }

        // Tests unitaires + contrat Pact consommateur (Surefire), puis tests PostgreSQL et
        // verification Pact cote fournisseur (Failsafe).
        stage('Vérification Maven') {
            steps {
                script {
                    if (isUnix()) {
                        sh 'mvn -B clean verify'
                    } else {
                        bat 'mvn -B clean verify'
                    }
                }
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/TEST-*.xml, target/failsafe-reports/TEST-*.xml',
                          allowEmptyResults: true
                    archiveArtifacts artifacts: 'target/pacts/*.json', allowEmptyArchive: true
                }
            }
        }

        // N'est atteinte que si la verification Pact (et tous les tests) ont reussi.
        stage('Promotion (démonstration)') {
            steps {
                echo "Contrat respecte : promotion autorisee pour le commit ${env.GIT_COMMIT}"
            }
        }
    }
}