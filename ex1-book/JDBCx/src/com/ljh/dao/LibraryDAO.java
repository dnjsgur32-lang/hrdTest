package com.ljh.dao;

import com.ljh.conn.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CheckedInputStream;

public class LibraryDAO {


    public void createTables() {
        String ddlBook = """
                CREATE TABLE IF NOT EXISTS Book (
                    BookID INT AUTO_INCREMENT PRIMARY KEY,
                    Title VARCHAR(200) NOT NULL,
                    Author VARCHAR(100),
                    Publisher VARCHAR(100),
                    Price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
                    PubYear YEAR,
                    CHECK (Price >= 0)
                """;

        String ddlMember = """
                        CREATE TABLE IF NOT EXISTS Member (
                        MemberID INT AUTO_INCREMENT PRIMARY KEY,
                        Name VARCHAR(50) NOT NULL,
                        Phone VARCHAR(30),
                        Address VARCHAR(200)
                """;

        String ddlRental = """
                        CREATE TABLE IF NOT EXISTS Rental (
                        RentalID INT AUTO_INCREMENT PRIMARY KEY,
                        MemberID INT NOT NULL,
                        BookID INT NOT NULL,
                        RentDate DATE NOT NULL,
                        ReturnDate DATE NULL,
                        CONSTRAINT fk_rental_member
                         FOREIGN KEY (MemberID) REFERENCES Member (MemberID)
                         ON UPDATE RESTRICT ON DELETE RESTRICT,
                        CONSTRAINT fk_rental_book
                        FOREIGN KEY (BookID) REFERENCES Book (BookID)
                        ON UPDATE RESTRICT ON DELETE RESTRICT,
                        INDEX idx_member (MemberID),
                        INDEX idx_book (BookID),
                """;
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement()) {
            st.execute(ddlBook);
            st.execute(ddlMember);
            st.execute(ddlRental);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void seedSampleData() {
        String insertMembers = """
                INSERT INTO Member(Name, Phone, Address)
                VALUES
                ('홍길동', '010-1111-2222', '서울'),
                ('김영희','010-3333-4444','부산')
                ON DUPLICATE KEY UPDATE Name=VALUES(Name);
                """;
        String insertBooks = """
                INSERT INTO Book(Title, Author, Publisher, Price, PubYear)
                VALUES ('자바의 정석','남궁성','도우출판',35000,2021),
                ('스프링 인 액션','크레이그 월즈','한빛',42000,2020),
                ('데이터베이스 시스템','엘마스리','피어슨',58000,2019),
                ('이펙티브 자바','조슈아 블로크','인사이트',55000,2023)
                ON DUPLICATE KEY UPDATE Title=VALUES(Title);
                """;

        String insertRental1 = """
                INSERT INTO Rental(MemberID, BookID, RentDate, ReturnDate)
                SELECT m.MemberID, b.BookID, '2025-09-20', NULL
                FROM Member m JOIN Book b ON m.Name='홍길동' AND b.Title='이펙티브 자바'
                WHERE NOT EXISTS (SELECT 1 FROM Rental r
                       WHERE r.MemberID=m.MemberID AND r.BookID=b.BookID AND r.RentDate='2025-09-20')
                LIMIT 1;""";

        String insertRental2 = """
                INSERT INTO Rental(MemberID, BookID, RentDate, ReturnDate)
                SELECT m.MemberID, b.BookID, '2025-09-10', '2025-09-15'
                FROM Member m JOIN Book b ON m.Name='홍길동' AND b.Title='스프링 인 액션'
                WHERE NOT EXISTS (SELECT 1 FROM Rental r
                      WHERE r.MemberID=m.MemberID AND r.BookID=b.BookID AND r.RentDate='2025-09-10')
                LIMIT 1;""";

        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement()) {
            st.executeUpdate(insertMembers);
            st.executeUpdate(insertBooks);
            st.executeUpdate(insertRental1);
            st.executeUpdate(insertRental2);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<String> q1BooksPubYearGte(int year) {
        String sql = "SELECT BookID, Title, Author, PubYear, " +
                "Price FROM Book WHERE PubYear, Title";
        List<String> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, year);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(String.format("[%d] %s / %s / %s / %,d원",
                            rs.getInt("BookID"),
                            rs.getString("Title"),
                            rs.getString("Author"),
                            rs.getString("PubYear"),
                            rs.getInt("Price")));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return out;
    }

    public List<String> q2RentalsByMemberName(String name) {
        String sql = """
                    SELECT r.RentalID, b.BookID, b.Title, r.RentDate, r.ReturnDate
                    FROM Rental r
                    JOIN Member m ON r.MemberID=m.MemberID
                    JOIN Book   b ON r.BookID=b.BookID
                    WHERE m.Name=?
                    ORDER BY r.RentDate DESC, r.RentalID DESC
                """;
        List<String> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(String.format("Rental#%d - Book#%d(%s) / 대출:%s / 반납:%s",
                            rs.getInt("RentalID"),
                            rs.getInt("BookID"),
                            rs.getString("Title"),
                            rs.getDate("RentDate"),
                            rs.getDate("ReturnDate")));
                }
            }
        }catch (Exception e) {e.printStackTrace();}
        return out;
    }

    public List<String> q3NotReturned() {String sql = """
            SELECT r.RentalID, m.Name, b.Title, r.RentDate
            FROM Rental r
            JOIN Member m ON r.MemberID=m.MemberID
            JOIN Book   b ON r.BookID=b.BookID
            WHERE r.ReturnDate IS NULL
            ORDER BY r.RentDate
        """;
        List<String> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(String.format("미반납: #%d / %s / %s / %s",
                        rs.getInt("RentalID"),
                        rs.getString("Name"),
                        rs.getString("Title"),
                        rs.getDate("RentDate")));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return out;
    }

    public List<String> q4RentalCountByBook() {
        String sql = """
            SELECT b.BookID, b.Title, COUNT(*) AS RentalCount
            FROM Rental r
            JOIN Book b ON r.BookID=b.BookID
            GROUP BY b.BookID, b.Title
            ORDER BY RentalCount DESC, b.Title
        """;
        List<String> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(String.format("Book#%d(%s) - 대출횟수: %d",
                        rs.getInt("BookID"),
                        rs.getString("Title"),
                        rs.getInt("RentalCount")));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return out;
    }

    public List<String> q5MostExpensive() {
        String sql = """
            SELECT BookID, Title, Author, Price, PubYear
            FROM Book
            WHERE Price = (SELECT MAX(Price) FROM Book)
            ORDER BY BookID
        """;
        List<String> out = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                out.add(String.format("최고가: Book#%d %s / %s / %,d원 / %s",
                        rs.getInt("BookID"),
                        rs.getString("Title"),
                        rs.getString("Author"),
                        rs.getInt("Price"),
                        rs.getString("PubYear")));
            }
        } catch (Exception e) { e.printStackTrace(); }
        return out;
    }
}
