package com.ljh.dao;

import com.ljh.conn.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ShopDAO {
    public void ensureSchema() {
        String dropSale = "DROP TABLE IF EXISTS Sale";
        String dropMember = "DROP TABLE IF EXISTS ShopMember";

        String createMember = """
                CREATE TABLE ShopMember (
                  CustNo int primary key auto_increment,
                  CustName varchar(30) not null ,
                  Phone varchar(15) UNIQUE ,
                  Address varchar(50),
                  JoinDate DATE not null ,
                  Grade ENUM('A','B','C') not null ,
                  City char(2),
                  INDEX ix_shopmember_grade(Grade),
                  INDEX ix_shopmember_joindate(JoinDate)
                )""";
        String createSale = """
                CREATE TABLE Sale (
                    SaleNo int primary key auto_increment,
                    CustNo int not null ,
                    Pcost int,
                    Amount int,
                    Price int,
                    PCode char(3),
                    CONSTRAINT fk_sale_member
                    FOREIGN KEY (CustNo) REFERENCES ShopMember(CustNo)
                        ON UPDATE CASCADE
                        ON DELETE CASCADE ,
                    INDEX ix_sale_custno (CustNo),
                    INDEX ix_sale_pcode (PCode)
                )""";

        try (Connection c = DBConnection.getConnection();
             Statement s = c.createStatement()) {
            s.execute(dropSale);
            s.execute(dropMember);
            s.execute(createMember);
            s.execute(createSale);
            System.out.println("스키마 생성 완료 (ShopMember, Sale).");
        } catch (SQLException e) {
            throw new RuntimeException("스키마 생성 실패: " + e.getMessage(), e);
        }
    }

    public void insertSampleData() {
        String insertMember = """
                INSERT INTO ShopMember (CustName, Phone, Address, JoinDate, Grade, City)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        String insertSale = """
                INSERT INTO Sale (CustNo, Pcost, Amount, Price, PCode)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(insertMember)) {
                insertMember(ps, "김준홍", "010-1234-5678", "서울시 강남구", "2020-01-01", "A", "01");
                insertMember(ps, "이수진", "010-2222-3333", "부산시 해운대구", "2021-03-15", "B", "02");
                insertMember(ps, "박민호", "010-7777-8888", "대구시 달서구", "2019-05-20", "C", "03");
                insertMember(ps, "새회원", "010-9999-8888", "서울시 중구", "2022-01-01", "B", "01");
            }
            List<Integer> custNos = fetchCustNosByName(conn, "김준홍", "이수진", "박민호", "새회원");

            try (PreparedStatement ps = conn.prepareStatement(insertSale)) {
                ps.setInt(1, custNos.get(0));
                ps.setInt(2, 1000);
                ps.setInt(3, 10);
                ps.setInt(4, 10000);
                ps.setString(5, "P01");
                ps.executeUpdate();

                ps.setInt(1, custNos.get(1));
                ps.setInt(2, 2000);
                ps.setInt(3, 5);
                ps.setInt(4, 10000);
                ps.setString(5, "P02");
                ps.executeUpdate();

                ps.setInt(1, custNos.get(2));
                ps.setInt(2, 1500);
                ps.setInt(3, 7);
                ps.setInt(4, 10500);
                ps.setString(5, "P03");
                ps.executeUpdate();

                ps.setInt(1, custNos.get(3));
                ps.setInt(2, 2050);
                ps.setInt(3, 10);
                ps.setInt(4, 20500);
                ps.setString(5, "P04");
                ps.executeUpdate();
            }
            conn.commit();
            System.out.println("샘플 데이터 입력 완료.");
        } catch (SQLException e) {
            throw new RuntimeException("샘플 데이터 입력 실패: " + e.getMessage(), e);
        }
    }

    public void printGradeA() {
        String sql = """
                SELECT CustName, Phone, Address, JoinDate
                FROM ShopMember
                WHERE Grade = 'A'
                ORDER BY JoinDate
                """;
        System.out.println("\n[A등급 회원 목록]");
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                System.out.printf("- %s / %s / 가입:%s%n",
                        rs.getString("CustName"),
                        rs.getString("Phone"),
                        rs.getDate("JoinDate"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("A등급 조회 실패: " + e.getMessage(), e);
        }
    }

    public void printJoinedAfter(String date) {
        String sql = """
                SELECT CustNo, CustName, Phone, JoinDate, Grade
                FROM ShopMember
                WHERE JoinDate >= ?
                ORDER BY JoinDate
                """;
        System.out.println("\n[" + date + " 이후 가입자]");
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    System.out.printf("- #%d %s (%s) / 가입:%s / 등급:%s%n",
                            rs.getInt("CustNo"),
                            rs.getString("CustName"),
                            rs.getString("Phone"),
                            rs.getDate("JoinDate"),
                            rs.getString("Grade"));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("가입일 필터 조회 실패: " + e.getMessage(), e);
        }
    }

    public void printMemberTotals() {
        String sql = """
                    SELECT m.CustNo, m.CustName, COALESCE(SUM(s.Price), 0) AS TotalPrice
                    FROM ShopMember m
                    LEFT JOIN Sale s ON s.CustNo = m.CustNo
                    GROUP BY m.CustNo, m.CustName
                    ORDER BY TotalPrice DESC, m.CustNo
                """;
        System.out.println("\n[회원별 총 구매금액]");
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                System.out.printf("- #%d %s : %,d원%n",
                        rs.getInt("CustNo"),
                        rs.getString("CustName"),
                        rs.getInt("TotalPrice"));
            }
        } catch (SQLException e) {
            throw new RuntimeException("회원별 총액 집계 실패: " + e.getMessage(), e);
        }
    }

    public void printTopCustomer() {
        String sql = """
                    SELECT m.CustNo, m.CustName, COALESCE(SUM(s.Price), 0) AS TotalPrice
                    FROM ShopMember m
                    LEFT JOIN Sale s ON s.CustNo = m.CustNo
                    GROUP BY m.CustNo, m.CustName
                    ORDER BY TotalPrice DESC, m.CustNo
                    LIMIT 1
                """;
        System.out.println("\n[최다 구매 고객]");
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                System.out.printf("TOP > #%d %s / 총액 %,d원%n",
                        rs.getInt("CustNo"),
                        rs.getString("CustName"),
                        rs.getInt("TotalPrice"));
            } else {
                System.out.println("데이터가 없습니다.");
            }
        } catch (SQLException e) {
            throw new RuntimeException("최다 고객 조회 실패: " + e.getMessage(), e);
        }
    }

    public void promoteMember(String custName, String newGrade) {
        String sql = "UPDATE ShopMember SET Grade = ? WHERE CustName = ?";
        System.out.printf("%n[등급 변경] %s → %s%n", custName, newGrade);
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, newGrade);
            ps.setString(2, custName);
            System.out.println("변경 건수: " + ps.executeUpdate());
        } catch (SQLException e) {
            throw new RuntimeException("등급 변경 실패: " + e.getMessage(), e);
        }
    }

    public void deleteMemberByCustNo(int custNo) {
        String sql = "DELETE FROM ShopMember WHERE CustNo = ?";
        System.out.printf("%n[회원 삭제] CustNo=%d (CASCADE)%n", custNo);
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, custNo);
            System.out.println("삭제 건수: " + ps.executeUpdate());
        } catch (SQLException e) {
            throw new RuntimeException("회원 삭제 실패: " + e.getMessage(), e);
        }
    }
    private void insertMember(PreparedStatement ps, String name, String phone,
                              String addr, String joinDate, String grade, String city) throws SQLException {
        ps.setString(1, name);
        ps.setString(2, phone);
        ps.setString(3, addr);
        ps.setDate(4, Date.valueOf(joinDate));
        ps.setString(5, grade);
        ps.setString(6, city);
        ps.executeUpdate();
    }

    private List<Integer> fetchCustNosByName(Connection conn, String... names) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT CustNo FROM ShopMember WHERE CustName = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (String n : names) {
                ps.setString(1, n);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) ids.add(rs.getInt("CustNo"));
                }
            }
        }
        return ids;
    }
}
