BANKING APP (Java + XAMPP MySQL)

SETUP
1. Start XAMPP > start Apache and MySQL.
2. Open http://localhost/phpmyadmin > Import > choose sql/banking_db.sql > Go.
3. Download MySQL Connector/J (Platform Independent, .zip) from
   https://dev.mysql.com/downloads/connector/j/  and copy the jar into the lib/ folder.
   (or from Maven Central: mysql-connector-j-8.4.0.jar)

RUN (command line, inside the BankingApp folder)
  Windows:
    javac -encoding UTF-8 -cp "lib/*" -d out src/*.java
    java -cp "out;lib/*" Main
  Mac/Linux:
    javac -encoding UTF-8 -cp "lib/*" -d out src/*.java
    java -cp "out:lib/*" Main

IDE (NetBeans/Eclipse/IntelliJ): add the jar to the project libraries, run Main.

If your MySQL root has a password, edit DatabaseConnection.java.

FILES
Account / Transaction     - data classes
BankingException          - validation errors
DatabaseConnection        - JDBC connection settings
BankService               - all 7 features + validation + DB transactions
Main                      - console menu
