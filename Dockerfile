# API, service и SQL-тесты в контейнере Maven.
# UI-тесты требуют Chrome и запускаются локально или в CI с установленным браузером.
FROM maven:3.9-eclipse-temurin-21

WORKDIR /workspace
COPY api-tests api-tests
WORKDIR /workspace/api-tests

CMD ["mvn", "-B", "test", "-Dtest=AuthApiTest,AppointmentsApiTest,AsthmaApiTest,AppointmentServiceTest,MeasurementServiceTest,AsthmaRiskEvaluatorTest,AsthmaDynamicsCalculatorTest,TreatmentPlanAdvisorTest,SqlChecksTest,AsthmaSqlChecksTest"]
