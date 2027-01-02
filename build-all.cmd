@echo off
REM Construit le jar de chaque microservice (tests ignores), avant docker compose up --build
for %%s in (discovery-service config-service customer-service ebank-service analytics-service credit-service releves-service ebank-bot gateway-service) do (
  echo === %%s
  pushd %%s
  call mvnw.cmd -q -DskipTests package
  if errorlevel 1 (
    popd
    echo Echec de la compilation de %%s
    exit /b 1
  )
  popd
)
echo Jars prets. Lancer : docker compose up -d --build
