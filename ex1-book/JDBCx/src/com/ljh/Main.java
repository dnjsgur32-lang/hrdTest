package com.ljh;

import com.ljh.dao.LibraryDAO;

import java.util.ArrayList;

public class Main {
    public static void main(String[] args) {
        var dao = new LibraryDAO();

        dao.createTables();
        dao.seedSampleData();

        print(" 2020년 이상 출판 도서");
        printRows(dao.q1BooksPubYearGte(2020));

        print(" '홍길동' 회원 대출 목록");
        printRows(dao.q2RentalsByMemberName("홍길동"));

        print(" 반납하지 않은 도서");
        printRows(dao.q3NotReturned());

        print(" 도서별 대출 횟수");
        printRows(dao.q4RentalCountByBook());

        print(" 가격이 가장 비싼 책");
        printRows(dao.q5MostExpensive());
    }

    private static void print(String title) {
        System.out.println("\n==== " + title + " ====");
    }

    private static void printRows(java.util.List<String> rows) {
        if (rows.isEmpty()) System.out.println("(결과 없음)");
        else rows.forEach(System.out::println);
    }
}
