pipeline {
    agent any

    options {
        skipDefaultCheckout()
    }

    environment {
        REGISTRE        = 'http://localhost:5000'   // API du registre OCI de TP (lecture du digest)
        REGISTRE_DOCKER = 'localhost:5000'          // nom utilise par docker build / push
        DEPOT           = 'code212-projets'
        // Chantier 03 : 'true' remplace l'image du tag dans le registre apres la publication,
        // pour provoquer le refus du controle de provenance. Remettre 'false' ensuite.
        SIMULER_SUBSTITUTION = 'false'
        // Chantier 06, amelioration du pipeline : limite la compilation JIT au niveau 1 dans la JVM de Maven
        // (les JVM de test recoivent le meme reglage par -DargLine). Hypothese : moins de temps de demarrage.
        MAVEN_OPTS = '-XX:TieredStopAtLevel=1'
    }

    stages {
        stage('Checkout') {
            steps {
                script {
                    def vars = checkout scm
                    env.GIT_COMMIT = vars.GIT_COMMIT
                    env.IMAGE_TAG = env.GIT_COMMIT.take(12)
                }
            }
        }

        // Tests unitaires + contrat Pact + tests PostgreSQL ; le JAR et le SBOM sont produits en phase package.
        stage('Vérification Maven') {
            steps {
                script { executer('mvn -B -ntp -DargLine=-XX:TieredStopAtLevel=1 clean verify') }
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/TEST-*.xml, target/failsafe-reports/TEST-*.xml',
                          allowEmptyResults: true
                }
            }
        }

        // Chantier 03 : image construite avec le Dockerfile, liee au commit, publiee dans le registre.
        stage('Image Docker') {
            steps {
                script {
                    def image = "${env.REGISTRE_DOCKER}/${env.DEPOT}:${env.IMAGE_TAG}"
                    executer("docker build --build-arg COMMIT_SHA=${env.GIT_COMMIT} -t ${image} .")
                    executer("docker push ${image}")
                    // Le digest est relu dans le registre, pas sur le poste qui a construit l'image.
                    env.DIGEST_PUBLIE = lire("${exeJava()} -cp target/classes ma.uca.code212.provenance.CliProvenance digest ${env.REGISTRE} ${env.DEPOT} ${env.IMAGE_TAG}")
                    echo "Image publiee : ${image}"
                    echo "Digest publie dans le registre : ${env.DIGEST_PUBLIE}"
                }
            }
        }

        stage('SBOM CycloneDX') {
            steps {
                script {
                    if (!fileExists('target/bom.json')) { error('SBOM target/bom.json absent') }
                    echo 'Perimetre du SBOM : dependances Maven du JAR (hors test), sans le JRE ni les paquets de l image de base.'
                }
            }
        }

        // Variante de provenance : le registre de TP (registry:2) ne gere pas les attestations signees.
        // Le job de confiance etablit donc un manifeste lie au commit, au build, au digest et au SBOM.
        stage('Manifeste de provenance') {
            steps {
                script {
                    executer("${exeJava()} -cp target/classes ma.uca.code212.provenance.CliProvenance manifeste provenance.json ${env.GIT_COMMIT} ${env.BUILD_NUMBER} ${env.DEPOT} ${env.IMAGE_TAG} ${env.DIGEST_PUBLIE} target/bom.json")
                    echo readFile('provenance.json')
                }
            }
        }

        // Simulation d'un remplacement de l'image dans le registre apres le build valide.
        stage('Substitution simulée') {
            when { expression { env.SIMULER_SUBSTITUTION == 'true' } }
            steps {
                script {
                    def image = "${env.REGISTRE_DOCKER}/${env.DEPOT}:${env.IMAGE_TAG}"
                    executer("docker build --build-arg COMMIT_SHA=${env.GIT_COMMIT} --build-arg VARIANTE=substituee -t ${image} .")
                    executer("docker push ${image}")
                    echo "Image remplacee dans le registre sous le meme tag ${env.IMAGE_TAG}"
                }
            }
        }

        // Echoue (code 1) si le digest du registre n'est pas celui du manifeste : la promotion n'a pas lieu.
        stage('Contrôle de provenance') {
            steps {
                script {
                    executer("${exeJava()} -cp target/classes ma.uca.code212.provenance.CliProvenance verifier provenance.json ${env.REGISTRE} ${env.GIT_COMMIT} target/bom.json")
                }
            }
        }

        // Chantier 04 : la modification Git du manifeste n'est preparee qu'apres le controle de provenance.
        // Elle n'est pas poussee par Jenkins : le patch est archive puis integre dans Git apres relecture.
        stage('Modification GitOps (après vérification)') {
            steps {
                script {
                    executer("${exeJava()} -cp target/classes ma.uca.code212.gitops.CliGitOps fixer k8s/deployment.yaml ${env.REGISTRE_DOCKER} provenance.json")
                    executer('git diff -- k8s/deployment.yaml > gitops.patch')
                    echo readFile('gitops.patch')
                }
            }
        }

        stage('Promotion (démonstration)') {
            steps {
                echo "Provenance confirmee : promotion autorisee pour le commit ${env.GIT_COMMIT}, image ${env.DIGEST_PUBLIE}"
            }
        }
    }

    post {
        always {
            archiveArtifacts artifacts: 'provenance.json, target/bom.json, target/pacts/*.json, gitops.patch',
                             allowEmptyArchive: true, fingerprint: true
        }
    }
}

def executer(String commande) {
    if (isUnix()) { sh commande } else { bat commande }
}

def lire(String commande) {
    def sortie = isUnix() ? sh(script: commande, returnStdout: true) : bat(script: '@' + commande, returnStdout: true)
    return sortie.trim()
}

def exeJava() {
    if (!env.JAVA_HOME) { return 'java' }
    return isUnix() ? "${env.JAVA_HOME}/bin/java" : "\"${env.JAVA_HOME}\\bin\\java.exe\""
}
