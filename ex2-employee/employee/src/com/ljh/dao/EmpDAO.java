package com.ljh.dao;

import com.ljh.conn.DBConnection;

import java.sql.*;

public class EmpDAO {

    private static final String T = "Employee";

    public void createTable() {
        String drop = "DROP TABLE IF EXISTS " + T;

        String ddl = String.format("""
                CREATE TABLE %s (
                  EmpNo INT PRIMARY KEY AUTO_INCREMENT,
                  EmpName VARCHAR(30) NOT NULL UNIQUE,
                  Dept VARCHAR(20) NOT NULL,
                  HireDate DATE NOT NULL,
                  Salary INT NOT NULL,
                  CHECK (Salary >= 2000000)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """, T);

        try (Connection conn = DBConnection.get();
             Statement st = conn.createStatement()) {
            st.executeUpdate(drop);
            st.executeUpdate(ddl);
            System.out.println("[OK] 테이블 생성 완료");
        } catch (Exception e) {
            System.out.println("[ERR] 테이블 생성 실패: " + e.getMessage());
        }
    }

    public void insertSamples() {
        String sql = "INSERT INTO " + T + " (EmpName, Dept, HireDate, Salary) VALUES (?,?,?,?)";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, "홍동동");
            ps.setString(2, "영업부");
            ps.setDate(3, Date.valueOf("2020-03-01"));
            ps.setInt(4, 2_500_000);
            ps.addBatch();

            ps.setString(1, "이순신");
            ps.setString(2, "인사부");
            ps.setDate(3, Date.valueOf("2019-07-15"));
            ps.setInt(4, 3_200_000);
            ps.addBatch();

            ps.setString(1, "강감찬");
            ps.setString(2, "개발부");
            ps.setDate(3, Date.valueOf("2021-01-10"));
            ps.setInt(4, 2_800_000);
            ps.addBatch();

            ps.executeBatch();
            System.out.println("[OK] 샘플 3건 INSERT 완료");
        } catch (Exception e) {
            System.out.println("[ERR] INSERT 실패: " + e.getMessage());
        }
    }

    public void selectDevDept() {
        String sql = "SELECT EmpNo, EmpName, Salary FROM " + T + " WHERE Dept='개발부'";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            System.out.println("== 개발부 사번/이름/급여 ==");
            while (rs.next()) {
                int empNo = rs.getInt("EmpNo");
                String name = rs.getString("EmpName");
                int salary = rs.getInt("Salary");
                System.out.printf("EmpNo=%d, EmpName=%s, Salary=%d%n", empNo, name, salary);
            }
        } catch (Exception e) {
            System.out.println("[ERR] SELECT(개발부) 실패: " + e.getMessage());
        }
    }

    public void selectHighSalary() {
        String sql = "SELECT EmpName, Dept FROM " + T + " WHERE Salary >= 3000000";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            System.out.println("== 급여 3,000,000원 이상 이름/부서 ==");
            while (rs.next()) {
                String name = rs.getString("EmpName");
                String dept = rs.getString("Dept");
                System.out.printf("EmpName=%s, Dept=%s%n", name, dept);
            }
        } catch (Exception e) {
            System.out.println("[ERR] SELECT(고액급여) 실패: " + e.getMessage());
        }
    }

    public void updateLee() {
        String sql = "UPDATE " + T + " SET Salary = ? WHERE EmpName = '이순신'";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, 3_500_000);
            int rows = ps.executeUpdate();
            System.out.println("[OK] UPDATE 이순신 급여 → 3,500,000원으로 인상 (행수=" + rows + ")");
        } catch (Exception e) {
            System.out.println("[ERR] UPDATE 실패: " + e.getMessage());
        }
    }

    public void deleteEmpNo1() {
        String sql = "DELETE FROM " + T + " WHERE EmpNo = 1";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            int rows = ps.executeUpdate();
            System.out.println("[OK] DELETE EmpNo=1 (행수=" + rows + ")");
        } catch (Exception e) {
            System.out.println("[ERR] DELETE 실패: " + e.getMessage());
        }
    }

    public void countByDept() {
        String sql = "SELECT Dept, COUNT(*) AS cnt FROM " + T + " GROUP BY Dept ORDER BY Dept";
        try (Connection conn = DBConnection.get();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            System.out.println("== 부서별 인원수 ==");
            while (rs.next()) {
                String dept = rs.getString("Dept");
                int cnt = rs.getInt("cnt");
                System.out.printf("%s: %d명%n", dept, cnt);
            }
        } catch (Exception e) {
            System.out.println("[ERR] 집계 실패: " + e.getMessage());
        }
    }
}
