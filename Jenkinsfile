
pipeline {
    agent {
        label 'windows-java21-agent'
    }
   tools {
       jdk 'jdk21'
       maven 'maven3'
   }

    environment {
        PIPELINE_START = '0'
        CHECKOUT_MS = '0'
        BUILD_MS = '0'
        TESTS_MS = '0'
        COVERAGE_MS = '0'
    }

    stages {
        stage('Checkout') {
            steps {
                script {
                    env.PIPELINE_START = "${System.currentTimeMillis()}"
                    def start = System.currentTimeMillis()

                    try {
                        echo 'Getting project source code'
                        checkout scm
                    } finally {
                        env.CHECKOUT_MS = "${System.currentTimeMillis() - start}"
                    }
                }
            }
        }

        stage('Build and Verify') {
            steps {
                script {
                    def start = System.currentTimeMillis()

                    try {
                        bat 'mvn clean verify'
                    } finally {
                        env.BUILD_MS = "${System.currentTimeMillis() - start}"
                    }
                }
            }
        }

        stage('Publish Test Results') {
            steps {
                script {
                    def start = System.currentTimeMillis()

                    try {
                        junit testResults: '**/target/surefire-reports/*.xml, **/target/failsafe-reports/*.xml',
                              allowEmptyResults: true
                    } finally {
                        env.TESTS_MS = "${System.currentTimeMillis() - start}"
                    }
                }
            }
        }

        stage('Code Coverage') {
            steps {
                script {
                    def start = System.currentTimeMillis()

                    try {
                        jacoco()
                    } finally {
                        env.COVERAGE_MS = "${System.currentTimeMillis() - start}"
                    }
                }
            }
        }
    }

    post {
        always {
            script {
                bat 'if not exist build-metrics mkdir build-metrics'

                def checkoutTime = env.CHECKOUT_MS.toLong()
                def buildTime = env.BUILD_MS.toLong()
                def testsTime = env.TESTS_MS.toLong()
                def coverageTime = env.COVERAGE_MS.toLong()

                def totalTime = env.PIPELINE_START == '0' ? 0 :
                    System.currentTimeMillis() - env.PIPELINE_START.toLong()

                def csv = """Stage,Duration_ms
Checkout,${checkoutTime}
Build and Verify,${buildTime}
Publish Test Results,${testsTime}
Code Coverage,${coverageTime}
Total,${totalTime}
"""

                writeFile file: 'build-metrics/timing.csv', text: csv

                echo """
                ========== PIPELINE TIMING REPORT ==========
                Stage                    | Duration (ms)
                -------------------------------------------
                Checkout                 | ${checkoutTime}
                Build and Verify         | ${buildTime}
                Publish Test Results     | ${testsTime}
                Code Coverage            | ${coverageTime}
                -------------------------------------------
                Total                    | ${totalTime}
                ===========================================
                """

                echo "CSV report created: build-metrics/timing.csv"
            }

            archiveArtifacts artifacts: 'target/*.jar, build-metrics/*.csv, target/site/jacoco/**',
                              fingerprint: true,
                              allowEmptyArchive: true
        }

        success {
            echo 'Build completed successfully!'
        }

        failure {
            echo 'Build failed!'
        }
    }
}
