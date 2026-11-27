INTEGRACION - GA8-220501096-AA1-EV01

1) FRONT-END (carpeta frontend/)
   Es la nueva version de ReservaTIC-frontend, adaptada a la API de ReservaTIC-backend.
   Reemplaza el contenido de tu carpeta ReservaTIC-frontend por el de frontend/
   (conserva tu carpeta .git). Luego, dentro de ReservaTIC-frontend:
       npm install
       npm test          (19 pruebas)
       npm run dev

2) BACK-END (carpeta backend-pruebas/)
   - pom.xml: igual al tuyo, mas la dependencia spring-boot-starter-test.
   - src/test/java/com/reservatic/service/: ReservaServiceTest y AuthServiceTest.
   Copia el pom.xml sobre el de ReservaTIC-backend y la carpeta src/test dentro de su src/.
   Ejecuta las pruebas con:  mvnw.cmd test   (o desde VS Code: Testing)