/**
 * OWASP Benchmark Project
 *
 * <p>This file is part of the Open Web Application Security Project (OWASP) Benchmark Project For
 * details, please see <a
 * href="https://owasp.org/www-project-benchmark/">https://owasp.org/www-project-benchmark/</a>.
 *
 * <p>The OWASP Benchmark is free software: you can redistribute it and/or modify it under the terms
 * of the GNU General Public License as published by the Free Software Foundation, version 2.
 *
 * <p>The OWASP Benchmark is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR
 * PURPOSE. See the GNU General Public License for more details.
 */
package org.owasp.benchmark.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.owasp.benchmark.service.pojo.XMLMessage;

public class DatabaseHelperTest {

    private static Connection connection;

    static {
        // DatabaseHelper's static initializer builds a Hibernate session factory. On the test
        // classpath the provided-scope javaee-api jar exposes the javax.validation API without a
        // provider, which makes Hibernate's bean-validation DDL step fail. At runtime in Tomcat
        // that API is absent and the step is skipped, so skip it here too.
        System.setProperty("javax.persistence.validation.mode", "none");
    }

    @BeforeAll
    static void setUp() throws Exception {
        connection = DriverManager.getConnection("jdbc:hsqldb:mem:databasehelpertest", "sa", "");
        try (Statement stmt = connection.createStatement()) {
            stmt.executeUpdate("CREATE TABLE TESTUSERS (userid int, username varchar(50))");
            stmt.executeUpdate("INSERT INTO TESTUSERS VALUES (1, 'User01')");
            stmt.executeUpdate("INSERT INTO TESTUSERS VALUES (2, 'User02')");
        }
    }

    @AfterAll
    static void tearDown() throws Exception {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("SHUTDOWN");
        }
        connection.close();
    }

    /**
     * The XMLMessage variant of printResults, used by the /getall endpoint in DataBaseServer,
     * should format rows like its HttpServletResponse twin: the first column of each row plain, and
     * every following column prefixed with the ", " separator. The old loop compared the 1-based
     * column index against 0, a branch that can never be taken, so every column including the first
     * was prefixed with the separator.
     */
    @Test
    void firstColumnOfEachRowHasNoLeadingSeparator() throws Exception {
        String sql = "SELECT userid, username FROM TESTUSERS ORDER BY userid";
        List<XMLMessage> resp = new ArrayList<XMLMessage>();

        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
            DatabaseHelper.printResults(statement, sql, resp);
        }

        assertEquals(7, resp.size(), "header + 2 rows of (2 columns + newline)");
        assertEquals("Your results are:\n", resp.get(0).getMsg());

        assertEquals("1", resp.get(1).getMsg(), "first column must have no separator prefix");
        assertEquals(",  User01", resp.get(2).getMsg(), "later columns carry the separator");
        assertEquals("\n", resp.get(3).getMsg());

        assertEquals("2", resp.get(4).getMsg(), "first column must have no separator prefix");
        assertEquals(",  User02", resp.get(5).getMsg(), "later columns carry the separator");
        assertEquals("\n", resp.get(6).getMsg());
    }
}
