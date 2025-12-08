// Pipeline-as-Code: This Jenkinsfile defines the entire CI/CD pipeline
// Load this file in Jenkins: New Item → Pipeline → Pipeline script from SCM → Script Path: Jenkinsfile
//
// Requirements:
// - Jenkins with Docker Pipeline plugin installed
// - Docker socket mounted to Jenkins container (for Docker agents)
// - Required plugins: Pipeline, Docker Pipeline, Allure, JUnit
//
// Setup Jenkins local:
//   docker compose -f docker/jenkins-compose.yml up -d
//   Or manually: docker run -d -p 8080:8080 -v jenkins_home:/var/jenkins_home -v /var/run/docker.sock:/var/run/docker.sock jenkins/jenkins:lts
//
pipeline {
  agent any

  options {
    timestamps()
    ansiColor('xterm')
    // Keep last 15 build histories in Jenkins (test results, artifacts, logs)
    // This preserves Jenkins build history while Docker cleanup runs automatically
    buildDiscarder(logRotator(numToKeepStr: '15'))
    // Allow concurrent builds for parallel test execution (faster overall)
    timeout(time: 30, unit: 'MINUTES')
    // Skip stages if no changes in relevant files
    skipStagesAfterUnstable()
  }

  environment {
    // Use custom image with pre-cached dependencies (no download needed)
    MAVEN_IMAGE = 'flight-booking-demo-maven:latest'
    ALLURE_RESULTS = 'target/allure-results'
    // Optimized Maven options: maximize performance with parallel builds and caching
    MAVEN_OPTS = '-Dmaven.test.failure.ignore=false -Xmx1536m -XX:+UseG1GC -Dmaven.wagon.http.retryHandler.count=3 -Dmaven.wagon.httpconnectionManager.ttlSeconds=120'
    // Disable Maven update checks, enable parallel builds (1 thread per CPU core)
    // Maven repository is cached via Docker volume (maven-repo-cache) - NO DOWNLOAD on subsequent builds!
    MAVEN_CLI_OPTS = '-B -T 1C -nsu -Dmaven.repo.local=/opt/maven/.m2/repository -Dmaven.artifact.threads=20 -Dmaven.compiler.useIncrementalCompilation=false'
    // Enable Docker BuildKit for faster builds with cache
    DOCKER_BUILDKIT = '1'
    COMPOSE_DOCKER_CLI_BUILD = '1'
    // Ensure TEST_SUITE defaults to 'all' if not set
    TEST_SUITE = "${params.TEST_SUITE ?: 'all'}"
  }

  parameters {
    choice(name: 'ENVIRONMENT', choices: ['qe', 'dev'], description: 'Execution target')
    choice(name: 'TEST_SUITE', choices: ['all', 'ui', 'api'], description: 'Subset to execute')
    booleanParam(name: 'PARALLEL_EXECUTION', defaultValue: true, description: 'Enable parallel TestNG runs')
    string(name: 'CUCUMBER_TAGS', defaultValue: '@ui', description: 'Cucumber tag expression for UI scenarios')
    booleanParam(name: 'FORCE_CLEAN', defaultValue: false, description: 'Force clean build (slower but ensures fresh build)')
    booleanParam(name: 'FORCE_REBUILD_IMAGE', defaultValue: false, description: 'Force rebuild Maven image even if exists')
  }

  stages {
    stage('Checkout') {
      steps {
        checkout scm
      }
    }

    stage('Build Maven Image') {
      steps {
        script {
          // Only build image if it doesn't exist or pom.xml changed or forced
          def imageExists = sh(
            script: 'docker images -q flight-booking-demo-maven:latest 2>/dev/null || true',
            returnStdout: true
          ).trim()
          
          // If FORCE_REBUILD_IMAGE=true, remove old latest image and all build-numbered images to ensure fresh build
          if (params.FORCE_REBUILD_IMAGE) {
            echo "FORCE_REBUILD_IMAGE=true: Cleaning up all old Maven images for fresh build..."
            sh '''
              # Remove latest image if exists
              docker rmi -f flight-booking-demo-maven:latest 2>/dev/null || true
              
              # Remove all build-numbered images (keep only current build number)
              docker images flight-booking-demo-maven --format "{{.Tag}}" | grep -E "^[0-9]+$" | while read -r tag; do
                if [ "$tag" != "${BUILD_NUMBER}" ]; then
                  docker rmi -f "flight-booking-demo-maven:$tag" 2>/dev/null || true
                fi
              done || true
              
              # Clean up dangling images from previous builds
              docker image prune -f --filter "dangling=true" 2>/dev/null || true
            '''
            imageExists = ''
          }
          
          def pomChanged = false
          if (!params.FORCE_REBUILD_IMAGE && imageExists) {
            // Check if pom.xml commit hash changed since image was built
            // Get current pom.xml commit hash
            def currentPomHash = sh(
              script: 'git log -1 --format=%H -- pom.xml 2>/dev/null || echo ""',
              returnStdout: true
            ).trim()
            
            // Get pom.xml commit hash stored in image label
            def imagePomHash = sh(
              script: 'docker inspect --format="{{index .Config.Labels \"pom.commit\"}}" flight-booking-demo-maven:latest 2>/dev/null || echo ""',
              returnStdout: true
            ).trim()
            
            if (currentPomHash && imagePomHash) {
              // Both hashes exist - compare them
              if (currentPomHash != imagePomHash) {
                pomChanged = true
                echo "pom.xml commit changed - rebuilding image (current: ${currentPomHash.take(7)}, image: ${imagePomHash.take(7)})"
              } else {
                echo "✓ pom.xml unchanged (commit: ${currentPomHash.take(7)}) - reusing existing image"
              }
            } else if (currentPomHash && !imagePomHash) {
              // Image exists but doesn't have label (old image from before label feature was added)
              // Reuse the image - label will be added automatically on next rebuild when pom.xml changes
              // This avoids unnecessary rebuilds just to add a label
              echo "✓ Image exists without pom.commit label - reusing existing image"
              echo "  (Label will be added automatically when image is rebuilt due to pom.xml changes)"
              // Don't rebuild - reuse existing image
            } else {
              // Can't determine, skip check (will use existing image)
              echo "Could not determine pom.xml status - using existing image"
            }
          }
          
          if (params.FORCE_REBUILD_IMAGE || !imageExists || pomChanged) {
            echo "Building Maven image (force=${params.FORCE_REBUILD_IMAGE}, exists=${imageExists}, pomChanged=${pomChanged})..."
            // Use BuildKit with cache mounts and inline cache for maximum speed
            // If force rebuild, don't use cache-from to ensure completely fresh build
            // Get current pom.xml commit hash to store in image label
            def pomCommitHash = sh(
              script: 'git log -1 --format=%H -- pom.xml 2>/dev/null || echo "unknown"',
              returnStdout: true
            ).trim()
            
            if (params.FORCE_REBUILD_IMAGE) {
              sh """
                DOCKER_BUILDKIT=1 docker build \
                  --no-cache \
                  --label pom.commit='${pomCommitHash}' \
                  --label build.number='${BUILD_NUMBER}' \
                  --progress=plain \
                  -t flight-booking-demo-maven:latest \
                  -t flight-booking-demo-maven:${BUILD_NUMBER} \
                  .
              """
            } else {
              sh """
                DOCKER_BUILDKIT=1 docker build \
                  --build-arg BUILDKIT_INLINE_CACHE=1 \
                  --cache-from flight-booking-maven:latest \
                  --label pom.commit='${pomCommitHash}' \
                  --label build.number='${BUILD_NUMBER}' \
                  --progress=plain \
                  -t flight-booking-demo-maven:latest \
                  -t flight-booking-demo-maven:${BUILD_NUMBER} \
                  .
              """
            }
            echo "✓ Maven image built successfully"
          } else {
            echo "✓ Maven image already exists, skipping build (saves ~2-5 minutes)"
          }
        }
      }
    }

    stage('Build') {
      agent {
        docker {
          image "${MAVEN_IMAGE}"
          // Mount Maven repository volume to cache dependencies between builds
          // Mount Docker socket for Docker-in-Docker support
          // Override entrypoint to allow Jenkins to run commands in container
          args '--entrypoint= -v /var/run/docker.sock:/var/run/docker.sock --shm-size=2g -v maven-repo-cache:/opt/maven/.m2/repository'
          reuseNode true
          alwaysPull false
        }
      }
      steps {
        script {
          // If FORCE_CLEAN=true, remove target/ directory and all test results to ensure completely fresh build
          if (params.FORCE_CLEAN) {
            echo "FORCE_CLEAN=true: Cleaning target/ directory and test results for fresh build..."
            sh '''
              # Remove entire target directory
              rm -rf target/ || true
              
              # Also clean up any leftover test results outside target (if any)
              rm -rf allure-results/ || true
              rm -rf surefire-reports/ || true
              
              # Clean up any stashed artifacts from previous builds
              # (Jenkins stash will overwrite, but we ensure clean state)
              echo "✓ Cleaned all build artifacts and test results"
            '''
          }
          
          // Use package instead of clean package for faster builds (unless forced)
          def cleanCmd = params.FORCE_CLEAN ? 'clean ' : ''
          
          sh """
            # Try offline mode first (fastest - uses cached dependencies from image)
            # Use parallel compilation (-T 1C) and skip tests for faster build
            mvn ${MAVEN_CLI_OPTS} -o ${cleanCmd}package -DskipTests=true -Dmaven.compiler.fork=true 2>/dev/null || \\
            # If offline fails, use online but disable update checks
            mvn ${MAVEN_CLI_OPTS} -nsu ${cleanCmd}package -DskipTests=true -Dmaven.compiler.fork=true
          """
          
          // Stash compiled classes and dependencies for test stages (exclude large files)
          stash includes: 'target/classes/**,target/test-classes/**,target/dependency/**,pom.xml', name: 'build-artifacts', excludes: 'target/surefire-reports/**,target/allure-results/**,target/site/**'
        }
      }
    }

    stage('Start Services') {
      steps {
        script {
          // If FORCE_CLEAN or FORCE_REBUILD_IMAGE=true, ensure all old containers are cleaned up
          if (params.FORCE_CLEAN || params.FORCE_REBUILD_IMAGE) {
            echo "Force clean mode: Ensuring all old test containers are stopped and removed..."
            sh '''
              # Stop and remove all old selenium containers
              docker ps -a --filter "name=selenium-grid" --format "{{.ID}}" | xargs -r docker rm -f 2>/dev/null || true
              
              # Stop and remove all old wiremock containers
              docker ps -a --filter "name=wiremock-service" --format "{{.ID}}" | xargs -r docker rm -f 2>/dev/null || true
              
              # Stop any containers using test ports
              docker ps -q --filter "publish=4444" | xargs -r docker stop 2>/dev/null || true
              docker ps -q --filter "publish=8081" | xargs -r docker stop 2>/dev/null || true
              
              # Remove stopped containers
              docker container prune -f 2>/dev/null || true
            '''
          }
          
          // Start Selenium Grid for UI tests
          if (params.TEST_SUITE == 'ui' || params.TEST_SUITE == 'all') {
            sh '''
              # Stop and remove existing selenium container if exists
              docker stop selenium-grid 2>/dev/null || true
              docker rm -f selenium-grid 2>/dev/null || true
              
              # Find and stop any container using port 4444
              CONTAINER_ID=$(docker ps -q --filter "publish=4444" 2>/dev/null || true)
              if [ -n "$CONTAINER_ID" ]; then
                echo "Found container using port 4444, stopping it..."
                docker stop $CONTAINER_ID 2>/dev/null || true
                docker rm -f $CONTAINER_ID 2>/dev/null || true
              fi
              
              # Wait a moment for port to be released
              sleep 2
              
              # Start Selenium Grid container
              docker run -d --name selenium-grid \
                --shm-size=2gb \
                -p 4444:4444 \
                -e SE_NODE_MAX_SESSIONS=4 \
                -e SE_NODE_OVERRIDE_MAX_SESSIONS=true \
                selenium/standalone-chrome:4.25.0
              
              # Wait for Selenium Grid to be ready
              echo "Waiting for Selenium Grid to be ready..."
              for i in {1..30}; do
                if curl -s http://localhost:4444/wd/hub/status | grep -q '"ready":true'; then
                  echo "✓ Selenium Grid is ready"
                  break
                fi
                echo "Waiting... ($i/30)"
                sleep 2
              done
            '''
          }
          
          // Start WireMock for API tests
          if (params.TEST_SUITE == 'api' || params.TEST_SUITE == 'all') {
            sh '''
              # Stop and remove existing wiremock container if exists
              docker stop wiremock-service 2>/dev/null || true
              docker rm -f wiremock-service 2>/dev/null || true
              
              # Find and stop any container using port 8081 (WireMock port, not Jenkins 8080)
              CONTAINER_ID=$(docker ps -q --filter "publish=8081" 2>/dev/null || true)
              if [ -n "$CONTAINER_ID" ]; then
                echo "Found container using port 8081, stopping it..."
                docker stop $CONTAINER_ID 2>/dev/null || true
                docker rm -f $CONTAINER_ID 2>/dev/null || true
              fi
              
              # Wait a moment for port to be released
              sleep 2
              
              # Verify wiremock directory exists before mounting
              WIREMOCK_DIR="${WORKSPACE}/src/test/resources/wiremock"
              echo "Checking WireMock directory: $WIREMOCK_DIR"
              if [ ! -d "$WIREMOCK_DIR" ]; then
                echo "⚠ ERROR: WireMock directory does not exist: $WIREMOCK_DIR"
                echo "Listing src/test/resources:"
                ls -la "${WORKSPACE}/src/test/resources/" || true
                exit 1
              fi
              
              echo "WireMock directory exists. Listing contents:"
              ls -la "$WIREMOCK_DIR" || true
              echo "Listing mappings directory:"
              ls -la "$WIREMOCK_DIR/mappings" || true
              
              # Start WireMock container first (without files)
              # Then copy files into it before WireMock fully initializes
              echo "Starting WireMock container..."
              docker run -d --name wiremock-service \\
                -p 8081:8081 \\
                wiremock/wiremock:3.9.1 \\
                --verbose --global-response-templating --port 8081
              
              # Wait a moment for container to start
              sleep 2
              
              # Check if container is running
              if ! docker ps --format "{{.Names}}" | grep -q "^wiremock-service$"; then
                echo "⚠ ERROR: WireMock container is not running!"
                echo "Container status:"
                docker ps -a --filter "name=wiremock-service" || true
                echo "Container logs:"
                docker logs wiremock-service --tail 50 || true
                exit 1
              fi
              
              # Ensure directories exist in container
              echo "Creating WireMock directories in container..."
              docker exec wiremock-service mkdir -p /home/wiremock/mappings /home/wiremock/__files || true
              
              # Copy files into container immediately (before WireMock fully initializes)
              echo "Copying WireMock files into container..."
              echo "Copying mappings files..."
              docker cp "$WIREMOCK_DIR/mappings/." wiremock-service:/home/wiremock/mappings/ || {
                echo "⚠ ERROR: Failed to copy mappings files"
                echo "Source directory contents:"
                ls -la "$WIREMOCK_DIR/mappings/" || true
                echo "Container directory check:"
                docker exec wiremock-service ls -la /home/wiremock/ || true
                docker logs wiremock-service --tail 20 || true
                exit 1
              }
              
              # Copy __files directory contents if it exists
              if [ -d "$WIREMOCK_DIR/__files" ]; then
                echo "Copying __files..."
                docker cp "$WIREMOCK_DIR/__files/." wiremock-service:/home/wiremock/__files/ || {
                  echo "⚠ WARNING: Failed to copy __files directory"
                }
              fi
              
              # Verify files were copied
              echo "Verifying copied files..."
              MAPPING_COUNT=$(docker exec wiremock-service ls /home/wiremock/mappings 2>/dev/null | wc -l || echo "0")
              echo "Found $MAPPING_COUNT mapping file(s) in container"
              
              if [ "$MAPPING_COUNT" -eq "0" ]; then
                echo "⚠ ERROR: No mapping files found after copy!"
                echo "Listing container directory:"
                docker exec wiremock-service ls -la /home/wiremock/mappings/ || true
                echo "Container logs:"
                docker logs wiremock-service --tail 30 || true
                exit 1
              fi
              
              # List files to confirm
              docker exec wiremock-service ls -la /home/wiremock/mappings/ || true
              if [ -d "$WIREMOCK_DIR/__files" ]; then
                docker exec wiremock-service ls -la /home/wiremock/__files/ || true
              fi
              
              # Give WireMock a moment to detect the files
              echo "Waiting for WireMock to detect files..."
              sleep 3
              
              # Check container logs
              echo "WireMock container logs:"
              docker logs wiremock-service --tail 30 || true
              
              # Use localhost:8081 for WireMock access
              # API tests container uses --network=host, so localhost:8081 is the correct URL
              # This matches docker-compose.yml flow where tests use http://wiremock:8081
              # but in Jenkins with --network=host, localhost:8081 is accessible
              WIREMOCK_HOST="localhost"
              WIREMOCK_PORT="8081"
              
              echo "Using localhost:8081 for WireMock (API tests container uses --network=host)"
              echo "Final WireMock endpoint: http://${WIREMOCK_HOST}:${WIREMOCK_PORT}"
              
              # Force WireMock to reload mappings via admin API
              echo "Attempting to reload mappings via admin API (using ${WIREMOCK_HOST}:${WIREMOCK_PORT})..."
              # First, wait for admin API to be available with timeout to avoid hanging
              # Accept 200, 302 (redirect), 405 (method not allowed) as valid responses
              for retry in 1 2 3 4 5; do
                ADMIN_CODE=$(curl -s --max-time 5 -o /dev/null -w "%{http_code}" "http://${WIREMOCK_HOST}:${WIREMOCK_PORT}/__admin" 2>/dev/null || echo "000")
                if [ "$ADMIN_CODE" = "200" ] || [ "$ADMIN_CODE" = "302" ] || [ "$ADMIN_CODE" = "405" ]; then
                  echo "Admin API is available (HTTP $ADMIN_CODE), triggering reload..."
                  # Use reset endpoint to reload all mappings from filesystem (follow redirects with -L, timeout 5s)
                  RELOAD_RESPONSE=$(curl -s --max-time 5 -L -X POST "http://${WIREMOCK_HOST}:${WIREMOCK_PORT}/__admin/mappings/reset" 2>/dev/null || echo "")
                  if [ -n "$RELOAD_RESPONSE" ]; then
                    echo "✓ Mappings reload triggered via API"
                  else
                    # Try alternative reload endpoint (timeout 5s)
                    curl -s --max-time 5 -L -X POST "http://${WIREMOCK_HOST}:${WIREMOCK_PORT}/__admin/mappings/reload" 2>/dev/null || true
                    echo "✓ Attempted reload via alternative endpoint"
                  fi
                  break
                else
                  echo "Admin API not ready yet (HTTP $ADMIN_CODE), waiting... ($retry/5)"
                  sleep 2
                fi
              done
              
              # Wait a bit more for reload to complete
              sleep 3
              
              # Wait for WireMock HTTP server to be ready
              # First check if container is still running
              if ! docker ps --format "{{.Names}}" | grep -q "^wiremock-service$"; then
                echo "⚠ ERROR: WireMock container stopped unexpectedly!"
                echo "Container logs:"
                docker logs wiremock-service --tail 100 || true
                exit 1
              fi
              
              # Check container health and logs for errors
              echo "Checking WireMock container health..."
              CONTAINER_STATUS=$(docker inspect wiremock-service --format='{{.State.Status}}' 2>/dev/null || echo "unknown")
              echo "Container status: $CONTAINER_STATUS"
              
              if [ "$CONTAINER_STATUS" != "running" ]; then
                echo "⚠ ERROR: WireMock container is not running (status: $CONTAINER_STATUS)"
                echo "Container logs:"
                docker logs wiremock-service --tail 100 || true
                exit 1
              fi
              
              # Try multiple methods to check if WireMock is listening
              # Method 1: Check if port is listening inside container (use curl instead of nc)
              echo "Checking if WireMock is listening on port 8081 inside container..."
              if docker exec wiremock-service sh -c "netstat -tln 2>/dev/null | grep -q ':8081' || ss -tln 2>/dev/null | grep -q ':8081' || curl -s --max-time 1 -o /dev/null http://localhost:8081/__admin 2>/dev/null"; then
                echo "✓ Port 8081 is listening inside container"
              else
                echo "⚠ WARNING: Port 8081 may not be listening inside container"
              fi
              
              # Method 2: Get container IP for reference (test containers use --network=host, so localhost works)
              # Note: Jenkins may be in a container and can't access WireMock via localhost:8081
              # But test containers use --network=host, so they CAN access WireMock via localhost:8081
              CONTAINER_IP=$(docker inspect wiremock-service --format='{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}' 2>/dev/null || echo "")
              if [ -n "$CONTAINER_IP" ]; then
                echo "WireMock container IP: $CONTAINER_IP (for reference)"
              fi
              
              # Always use localhost for test containers (they use --network=host)
              # The health check will verify WireMock is working from inside the container itself
              WIREMOCK_HOST="localhost"
              echo "Using WireMock host: localhost (test containers use --network=host)"
              
              # Wait for WireMock HTTP server to be ready
              # Note: Jenkins runs in a container and may not be able to access WireMock via localhost:8081
              # However, test containers use --network=host, so they CAN access WireMock via localhost:8081
              # We verify WireMock is working by checking from INSIDE the WireMock container itself
              # Accept 200, 302 (redirect), 405 (method not allowed) as valid responses
              MAX_WAIT=30
              i=1
              while [ $i -le $MAX_WAIT ]; do
                # Check WireMock from inside its own container (most reliable method)
                # This works regardless of Jenkins container network configuration
                HTTP_CODE=$(docker exec wiremock-service curl -s --max-time 5 -o /dev/null -w "%{http_code}" "http://localhost:8081/__admin" 2>/dev/null || echo "000")
                
                # Also try from Jenkins host as secondary check (may fail if Jenkins is in container)
                if [ "$HTTP_CODE" = "000" ]; then
                  # Try from Jenkins host (may not work if Jenkins is in container)
                  HTTP_CODE_HOST=$(curl -s --max-time 2 -o /dev/null -w "%{http_code}" "http://${WIREMOCK_HOST}:${WIREMOCK_PORT}/__admin" 2>/dev/null || echo "000")
                  # If host check works, use that code; otherwise keep container check result
                  if [ "$HTTP_CODE_HOST" != "000" ] && [ "$HTTP_CODE_HOST" != "" ]; then
                    HTTP_CODE="$HTTP_CODE_HOST"
                    echo "WireMock accessible from Jenkins host (HTTP $HTTP_CODE)"
                  fi
                fi
                
                if [ "$HTTP_CODE" = "200" ] || [ "$HTTP_CODE" = "302" ] || [ "$HTTP_CODE" = "405" ]; then
                  echo "✓ WireMock HTTP server is responding (HTTP $HTTP_CODE) - verified from inside container"
                  echo "  Note: Test containers use --network=host, so they can access WireMock via localhost:8081"
                  break
                fi
                if [ $i -eq $MAX_WAIT ]; then
                  echo "⚠ ERROR: WireMock HTTP server not responding after $((MAX_WAIT * 2)) seconds"
                  echo "Last HTTP code from container check: $HTTP_CODE"
                  echo "Container status:"
                  docker ps --filter "name=wiremock-service" || true
                  echo "Container logs (last 100 lines):"
                  docker logs wiremock-service --tail 100 || true
                  echo "Container network info:"
                  docker inspect wiremock-service --format='{{range .NetworkSettings.Networks}}Network: {{.NetworkID}}, IP: {{.IPAddress}}, Gateway: {{.Gateway}}{{end}}' || true
                  echo "Testing from inside WireMock container:"
                  docker exec wiremock-service curl -s --max-time 2 -v "http://localhost:8081/__admin" 2>&1 | head -20 || true
                  echo ""
                  echo "Note: If Jenkins is in a container, it may not access WireMock via localhost:8081"
                  echo "      However, test containers use --network=host and WILL be able to access it"
                  exit 1
                fi
                echo "Waiting for WireMock HTTP server... ($i/$MAX_WAIT) (HTTP code from container: $HTTP_CODE)"
                sleep 2
                i=$((i + 1))
              done
              
              # Now check if mappings are loaded (check from inside container)
              echo "Checking if WireMock mappings are loaded..."
              MAX_MAPPING_WAIT=20
              i=1
              while [ $i -le $MAX_MAPPING_WAIT ]; do
                # Get mappings via admin API from inside WireMock container (most reliable)
                RESPONSE=$(docker exec wiremock-service curl -s --max-time 5 -L "http://localhost:8081/__admin/mappings" 2>/dev/null || echo "")
                if [ -n "$RESPONSE" ]; then
                  # Check if response contains mappings array
                  if echo "$RESPONSE" | grep -q '"mappings"'; then
                    # Count mapping entries
                    MAPPINGS_COUNT=$(echo "$RESPONSE" | grep -c '"id"' || echo "0")
                    if [ "$MAPPINGS_COUNT" -gt "0" ]; then
                      echo "✓ WireMock is ready with $MAPPINGS_COUNT stub(s) loaded"
                      break
                    elif [ $i -eq $MAX_MAPPING_WAIT ]; then
                      echo "⚠ WARNING: WireMock is ready but no stubs found in API response"
                      echo "Response preview: $(echo "$RESPONSE" | head -c 200)"
                      echo "Trying to trigger reload via admin API..."
                      # Try to reload mappings via admin API from inside container
                      docker exec wiremock-service curl -s --max-time 5 -L -X POST "http://localhost:8081/__admin/mappings/reset" 2>/dev/null || true
                      sleep 3
                      # Check again from inside container
                      RESPONSE2=$(docker exec wiremock-service curl -s --max-time 5 -L "http://localhost:8081/__admin/mappings" 2>/dev/null || echo "")
                      MAPPINGS_COUNT2=$(echo "$RESPONSE2" | grep -c '"id"' || echo "0")
                      if [ "$MAPPINGS_COUNT2" -gt "0" ]; then
                        echo "✓ WireMock reloaded successfully with $MAPPINGS_COUNT2 stub(s)"
                        break
                      else
                        echo "⚠ Continuing anyway - files are present in container"
                        break
                      fi
                    fi
                  fi
                fi
                echo "Waiting for mappings to load... ($i/$MAX_MAPPING_WAIT)"
                sleep 2
                i=$((i + 1))
              done
              
              # Final verification - test a simple endpoint from inside container
              echo "Performing final verification - testing a WireMock endpoint..."
              TEST_RESPONSE=$(docker exec wiremock-service curl -s --max-time 5 -w "\\nHTTP_CODE:%{http_code}" "http://localhost:8081/api/flights/availability?from=Boston&to=Rome" 2>/dev/null || echo "ERROR")
              HTTP_CODE=$(echo "$TEST_RESPONSE" | grep "HTTP_CODE" | cut -d: -f2 || echo "000")
              
              # If endpoint test fails, check mappings again and try one more reload
              if [ "$HTTP_CODE" != "200" ] && [ "$HTTP_CODE" != "404" ]; then
                echo "⚠ WARNING: WireMock endpoint test returned HTTP $HTTP_CODE"
                echo "Response: $(echo "$TEST_RESPONSE" | head -c 200)"
                echo "Checking mappings status again..."
                
                # Verify files are still in container
                docker exec wiremock-service ls -la /home/wiremock/mappings/ || true
                
                # Try one more reload from inside container
                echo "Attempting final reload of mappings..."
                docker exec wiremock-service curl -s --max-time 5 -L -X POST "http://localhost:8081/__admin/mappings/reset" 2>/dev/null || true
                sleep 5
                
                # Test again from inside container
                TEST_RESPONSE2=$(docker exec wiremock-service curl -s --max-time 5 -w "\\nHTTP_CODE:%{http_code}" "http://localhost:8081/api/flights/availability?from=Boston&to=Rome" 2>/dev/null || echo "ERROR")
                HTTP_CODE2=$(echo "$TEST_RESPONSE2" | grep "HTTP_CODE" | cut -d: -f2 || echo "000")
                
                if [ "$HTTP_CODE2" = "200" ] || [ "$HTTP_CODE2" = "404" ]; then
                  echo "✓ WireMock endpoint test successful after reload (HTTP $HTTP_CODE2)"
                else
                  echo "⚠ WARNING: WireMock endpoint test failed (HTTP $HTTP_CODE2)"
                  echo "Note: Test containers use --network=host and should be able to access WireMock"
                  echo "Container logs:"
                  docker logs wiremock-service --tail 50 || true
                fi
              else
                echo "✓ WireMock endpoint test successful (HTTP $HTTP_CODE)"
              fi
              
              # Save WireMock URL to file for API tests stage to use
              # Note: API tests container uses --network=host, so it can access localhost:8081
              # Always use localhost:8081 for API tests because the container uses --network=host
              # This matches docker-compose.yml configuration where tests use http://wiremock:8081
              # but in Jenkins with --network=host, localhost:8081 is the correct URL
              API_WIREMOCK_URL="http://localhost:8081"
              echo "API tests container uses --network=host, using localhost:8081 (matches docker-compose.yml flow)"
              
              echo "Saving WireMock URL for API tests: $API_WIREMOCK_URL"
              echo "$API_WIREMOCK_URL" > "${WORKSPACE}/.wiremock-url" || true
              echo "WireMock URL saved: $API_WIREMOCK_URL"
            '''
          }
        }
      }
    }

    stage('Tests') {
      parallel {
        stage('UI Tests') {
          when {
            anyOf {
              expression { params.TEST_SUITE == 'ui' }
              expression { params.TEST_SUITE == 'all' }
            }
          }
          agent {
            docker {
              image "${MAVEN_IMAGE}"
              // Mount Maven repository volume to reuse cached dependencies
              // Override entrypoint to allow Jenkins to run commands in container
              // Use host network to access Selenium Grid on localhost
              args '--entrypoint= --network=host -v /var/run/docker.sock:/var/run/docker.sock --shm-size=2g -v maven-repo-cache:/opt/maven/.m2/repository'
              reuseNode true
              alwaysPull false
            }
          }
          steps {
            script {
              // If FORCE_CLEAN=true, clean up any old test results before running tests
              if (params.FORCE_CLEAN) {
                echo "FORCE_CLEAN=true: Cleaning old test results before UI tests..."
                sh '''
                  rm -rf target/allure-results/ || true
                  rm -rf target/surefire-reports/ || true
                '''
              }
              
              // Unstash build artifacts to avoid recompilation
              unstash 'build-artifacts'
              
              // Cleanup old test reports to prevent showing results from previous builds
              // This is especially important when TEST_SUITE=ui or api (not 'all')
              // to avoid displaying stale API/UI test results
              sh '''
                echo "Cleaning up old test reports to prevent stale results..."
                rm -rf target/surefire-reports/*.xml || true
                rm -rf target/allure-results/* || true
                echo "✓ Old test reports cleaned"
              '''
              
              def tagExpression = params.CUCUMBER_TAGS?.trim() ?: '@ui'
              // Don't use 'clean' when running in parallel (UI and API tests share workspace)
              // Clean causes file lock conflicts when both tests run simultaneously
              // Since we unstash build artifacts, clean is not needed anyway
              def cleanCmd = ''
              if (params.FORCE_CLEAN && (params.TEST_SUITE != 'all')) {
                // Only use clean if running a single test suite (not parallel)
                cleanCmd = 'clean '
              }
              // Optimize test execution: use parallel threads based on CPU cores
              def parallelThreads = sh(script: 'echo $(( $(nproc) * 2 ))', returnStdout: true).trim() ?: '4'

              sh """
                # Ensure surefire directory exists to avoid parallel execution conflicts
                # Create directories with explicit verification to prevent Surefire plugin errors
                mkdir -p target/surefire target/surefire-reports target/allure-results || true
                
                # Verify directories exist (defensive programming)
                if [ ! -d target/surefire ]; then
                  mkdir -p target/surefire
                fi
                if [ ! -d target/surefire-reports ]; then
                  mkdir -p target/surefire-reports
                fi
                if [ ! -d target/allure-results ]; then
                  mkdir -p target/allure-results
                fi
                
                # Try offline mode first (fastest)
                # Use parallel test execution with optimized thread count
                # Override browser config to use remote Selenium Grid
                mvn ${MAVEN_CLI_OPTS} -o ${cleanCmd}test \\
                  -Denv=${params.ENVIRONMENT} \\
                  -Dbrowser=remote \\
                  -DgridUrl=http://localhost:4444/wd/hub \\
                  -Dcucumber.filter.tags='${tagExpression}' \\
                  -Dparallel.execution=${params.PARALLEL_EXECUTION} \\
                  -Dsurefire.parallel.threads=${parallelThreads} \\
                  -Dsurefire.parallel.mode=classes \\
                  -Dtest='**/runners/CucumberUiTestRunner.java' \\
                  -DskipTests=false \\
                  -Dmaven.test.failure.ignore=false 2>/dev/null || \\
                # Fallback to online if needed
                mvn ${MAVEN_CLI_OPTS} -nsu ${cleanCmd}test \\
                  -Denv=${params.ENVIRONMENT} \\
                  -Dbrowser=remote \\
                  -DgridUrl=http://localhost:4444/wd/hub \\
                  -Dcucumber.filter.tags='${tagExpression}' \\
                  -Dparallel.execution=${params.PARALLEL_EXECUTION} \\
                  -Dsurefire.parallel.threads=${parallelThreads} \\
                  -Dsurefire.parallel.mode=classes \\
                  -Dtest='**/runners/CucumberUiTestRunner.java'
              """
            }
          }
          post {
            always {
              archiveArtifacts artifacts: 'target/allure-results/**,target/surefire-reports/**', allowEmptyArchive: true
            }
          }
        }

        stage('API Tests') {
          when {
            anyOf {
              expression { params.TEST_SUITE == 'api' }
              expression { params.TEST_SUITE == 'all' }
            }
          }
          agent {
            docker {
              image "${MAVEN_IMAGE}"
              // Mount Maven repository volume to reuse cached dependencies
              // Override entrypoint to allow Jenkins to run commands in container
              // Use host network to access WireMock service on localhost:8081
              args '--entrypoint= --network=host -v /var/run/docker.sock:/var/run/docker.sock --shm-size=2g -v maven-repo-cache:/opt/maven/.m2/repository'
              reuseNode true
              alwaysPull false
            }
          }
          steps {
            script {
              // If FORCE_CLEAN=true, clean up any old test results before running tests
              if (params.FORCE_CLEAN) {
                echo "FORCE_CLEAN=true: Cleaning old test results before API tests..."
                sh '''
                  rm -rf target/allure-results/ || true
                  rm -rf target/surefire-reports/ || true
                '''
              }
              
              // Unstash build artifacts to avoid recompilation
              unstash 'build-artifacts'
              
              // Cleanup old test reports to prevent showing results from previous builds
              // This is especially important when TEST_SUITE=ui or api (not 'all')
              // to avoid displaying stale API/UI test results
              sh '''
                echo "Cleaning up old test reports to prevent stale results..."
                rm -rf target/surefire-reports/*.xml || true
                rm -rf target/allure-results/* || true
                echo "✓ Old test reports cleaned"
              '''
              
              // Don't use 'clean' when running in parallel (UI and API tests share workspace)
              // Clean causes file lock conflicts when both tests run simultaneously
              // Since we unstash build artifacts, clean is not needed anyway
              def cleanCmd = ''
              if (params.FORCE_CLEAN && (params.TEST_SUITE != 'all')) {
                // Only use clean if running a single test suite (not parallel)
                cleanCmd = 'clean '
              }
              // Optimize test execution: use parallel threads based on CPU cores
              def parallelThreads = sh(script: 'echo $(( $(nproc) * 2 ))', returnStdout: true).trim() ?: '4'
              
              // Read WireMock URL from file (set by Start Services stage)
              def wiremockUrl = 'http://localhost:8081' // default fallback
              try {
                if (fileExists('.wiremock-url')) {
                  wiremockUrl = readFile('.wiremock-url').trim()
                  echo "Using WireMock URL from Start Services stage: ${wiremockUrl}"
                } else {
                  echo "⚠ WARNING: .wiremock-url file not found, using default: ${wiremockUrl}"
                  echo "This may cause API tests to fail if WireMock is not accessible at default URL"
                }
              } catch (Exception e) {
                echo "⚠ WARNING: Could not read .wiremock-url file: ${e.getMessage()}, using default: ${wiremockUrl}"
              }

              sh """
                # Ensure surefire directory exists to avoid parallel execution conflicts
                # Create directories with explicit verification to prevent Surefire plugin errors
                mkdir -p target/surefire target/surefire-reports target/allure-results || true
                
                # Verify directories exist (defensive programming)
                if [ ! -d target/surefire ]; then
                  mkdir -p target/surefire
                fi
                if [ ! -d target/surefire-reports ]; then
                  mkdir -p target/surefire-reports
                fi
                if [ ! -d target/allure-results ]; then
                  mkdir -p target/allure-results
                fi
                
                # Try offline mode first (fastest)
                # Use parallel test execution for API tests
                # Override apiBaseUrl to use WireMock service URL detected in Start Services stage
                # Disable embedded WireMock to use external Docker container
                mvn ${MAVEN_CLI_OPTS} -o ${cleanCmd}test \\
                  -Denv=${params.ENVIRONMENT} \\
                  -DapiBaseUrl=${wiremockUrl} \\
                  -Dwiremock.embedded=false \\
                  -Dtest=**/api/**/*Test.java \\
                  -Dsurefire.parallel.threads=${parallelThreads} \\
                  -Dsurefire.parallel.mode=classes \\
                  -DskipTests=false \\
                  -Dmaven.test.failure.ignore=false 2>/dev/null || \\
                # Fallback to online if needed
                mvn ${MAVEN_CLI_OPTS} -nsu ${cleanCmd}test \\
                  -Denv=${params.ENVIRONMENT} \\
                  -DapiBaseUrl=${wiremockUrl} \\
                  -Dwiremock.embedded=false \\
                  -Dtest=**/api/**/*Test.java \\
                  -Dsurefire.parallel.threads=${parallelThreads} \\
                  -Dsurefire.parallel.mode=classes
              """
            }
          }
          post {
            always {
              archiveArtifacts artifacts: 'target/allure-results/**,target/surefire-reports/**', allowEmptyArchive: true
            }
          }
        }
      }
    }

    stage('Stop Services') {
      steps {
        script {
          // Cleanup Selenium Grid container
          if (params.TEST_SUITE == 'ui' || params.TEST_SUITE == 'all') {
            sh '''
              docker stop selenium-grid 2>/dev/null || true
              docker rm selenium-grid 2>/dev/null || true
              echo "✓ Selenium Grid stopped and removed"
            '''
          }
          
          // Cleanup WireMock container
          if (params.TEST_SUITE == 'api' || params.TEST_SUITE == 'all') {
            sh '''
              docker stop wiremock-service 2>/dev/null || true
              docker rm wiremock-service 2>/dev/null || true
              echo "✓ WireMock stopped and removed"
            '''
          }
        }
      }
    }

    stage('Allure Report') {
      steps {
        script {
          if (fileExists(ALLURE_RESULTS)) {
            def allureAvailable = false
            if (isUnix()) {
              allureAvailable = sh(script: 'command -v allure >/dev/null 2>&1 && echo true || echo false', returnStdout: true).trim() == 'true'
            } else {
              allureAvailable = bat(script: 'where allure >nul 2>&1 && echo true || echo false', returnStdout: true).trim().toLowerCase().contains('true')
            }
            
            if (allureAvailable) {
              try {
                allure includeProperties: false, jdk: '', results: [[path: ALLURE_RESULTS]]
              } catch (Exception e) {
                echo "⚠ WARNING: Allure report generation failed: ${e.getMessage()}"
                echo "This is usually because Allure commandline is not installed in Jenkins."
                echo "To fix: Manage Jenkins → Global Tool Configuration → Allure Commandline → Add installation"
                echo "Allure results are still archived as artifacts for manual report generation."
              }
            } else {
              echo '⚠ WARNING: Allure CLI not found on this Jenkins node - skipping report publishing. Install Allure commandline to enable this stage.'
            }
          } else {
            echo 'Allure results not found; skipping report publishing.'
          }
        }
      }
    }

    stage('Cleanup Docker Resources') {
      steps {
        script {
          // If FORCE_CLEAN or FORCE_REBUILD_IMAGE=true, perform more aggressive cleanup
          if (params.FORCE_CLEAN || params.FORCE_REBUILD_IMAGE) {
            sh '''
              echo "Force clean mode: Performing aggressive cleanup..."
              echo "Cleaning up Docker resources to prevent accumulation..."
              
              # Clean up old flight-booking-demo-maven images
              # Force mode: Remove all old build-numbered images except current
              echo "Cleaning up old flight-booking-demo-maven images..."
              docker images flight-booking-demo-maven --format "{{.Tag}}" | grep -E "^[0-9]+$" | while read -r tag; do
                if [ "$tag" != "${BUILD_NUMBER}" ]; then
                  docker rmi -f "flight-booking-demo-maven:$tag" 2>/dev/null || true
                fi
              done || true
              
              # Clean up dangling images (unused intermediate layers)
              echo "Cleaning up dangling images..."
              docker image prune -af --filter "dangling=true" 2>/dev/null || true
              echo "✓ Cleaned up dangling images"
              
              # Clean up stopped containers
              echo "Cleaning up old stopped containers..."
              docker container prune -f 2>/dev/null || true
              echo "✓ Cleaned up old stopped containers"
              
              # Clean up unused volumes (except jenkins_home and maven-repo-cache)
              echo "Checking for unused volumes..."
              docker volume ls -q | while read -r vol; do
                if [ "$vol" != "jenkins_home" ] && [ "$vol" != "maven-repo-cache" ]; then
                  USED=$(docker ps -a --filter "volume=$vol" --format "{{.Names}}" || true)
                  if [ -z "$USED" ]; then
                    docker volume rm "$vol" 2>/dev/null && echo "  ✓ Removed unused volume: $vol" || true
                  fi
                fi
              done
              
              echo "✓ Docker cleanup completed (force clean mode)"
            '''
          } else {
            sh '''
              echo "Cleaning up Docker resources to prevent accumulation..."
              
              # Clean up old flight-booking-demo-maven images (keep latest and last 5 builds by build number)
              echo "Cleaning up old flight-booking-demo-maven images..."
              IMAGES_TO_KEEP=6  # latest + 5 recent builds
              
              # Get all image tags (excluding 'latest'), sort by number, keep newest 5
              ALL_TAGS=$(docker images flight-booking-demo-maven --format "{{.Tag}}" | grep -v "^latest$" | grep -E "^[0-9]+$" | sort -rn || true)
              
              if [ -n "$ALL_TAGS" ]; then
                # Count total images
                TOTAL=$(echo "$ALL_TAGS" | wc -l)
                
                if [ "$TOTAL" -gt 5 ]; then
                  # Get tags to remove (skip first 5, keep them)
                  TAGS_TO_REMOVE=$(echo "$ALL_TAGS" | tail -n +$((5 + 1)))
                  
                  if [ -n "$TAGS_TO_REMOVE" ]; then
                    echo "$TAGS_TO_REMOVE" | while read -r tag; do
                      docker rmi "flight-booking-demo-maven:$tag" 2>/dev/null || true
                    done
                    REMOVED_COUNT=$(echo "$TAGS_TO_REMOVE" | wc -l)
                    echo "✓ Removed $REMOVED_COUNT old flight-booking-demo-maven images (kept latest + 5 recent builds)"
                  fi
                else
                  echo "✓ Only $TOTAL build image(s) found, keeping all"
                fi
              else
                echo "✓ No numbered build images found (only latest or none)"
              fi
              
              # Clean up dangling images (unused intermediate layers)
              echo "Cleaning up dangling images..."
              docker image prune -f --filter "dangling=true" 2>/dev/null || true
              echo "✓ Cleaned up dangling images"
              
              # Clean up stopped containers older than 1 hour (not used by Jenkins)
              echo "Cleaning up old stopped containers..."
              docker container prune -f --filter "until=1h" 2>/dev/null || true
              echo "✓ Cleaned up old stopped containers"
              
              # Clean up unused volumes (except jenkins_home and maven-repo-cache)
              echo "Checking for unused volumes..."
              docker volume ls -q | while read -r vol; do
                if [ "$vol" != "jenkins_home" ] && [ "$vol" != "maven-repo-cache" ]; then
                  USED=$(docker ps -a --filter "volume=$vol" --format "{{.Names}}" || true)
                  if [ -z "$USED" ]; then
                    docker volume rm "$vol" 2>/dev/null && echo "  ✓ Removed unused volume: $vol" || true
                  fi
                fi
              done
              
              echo "✓ Docker cleanup completed (Jenkins history preserved)"
            '''
          }
        }
      }
    }
  }

  post {
    success {
      echo 'Flight booking quality gate passed ✅'
    }
    failure {
      echo 'Flight booking pipeline failed ❌'
    }
    always {
      junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
      script {
        def status = sh(
          script: '''
set -e
if ! ls target/surefire-reports/*.xml >/dev/null 2>&1; then
  echo NO_REPORTS
  exit 0
fi

python3 - <<'PY'
import glob
import xml.etree.ElementTree as ET

paths = glob.glob('target/surefire-reports/*.xml')
status = "OK"
for path in paths:
    try:
        root = ET.parse(path).getroot()
    except ET.ParseError:
        continue
    failures = int(root.get('failures') or 0)
    errors = int(root.get('errors') or 0)
    if failures > 0 or errors > 0:
        status = "FAIL"
        break

print(status)
PY
''',
          returnStdout: true
        ).trim()

        if (status == 'NO_REPORTS') {
          echo 'No Surefire XML reports were found; leaving build result unchanged.'
          return
        }

        if (status == 'OK' && currentBuild.currentResult == 'UNSTABLE') {
          echo 'No test failures detected in Surefire reports; setting build result to SUCCESS.'
          currentBuild.result = 'SUCCESS'
        }
      }
    }
  }
}
