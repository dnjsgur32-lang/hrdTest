package com.ljh;

import com.ljh.dao.ShopDAO;

public class Main {
    public static void main(String[] args) {
        ShopDAO dao = new ShopDAO();

        dao.ensureSchema();

        dao.insertSampleData();

        dao.printGradeA();

        dao.printJoinedAfter("2020-01-01");

        dao.printMemberTotals();

        dao.printTopCustomer();

        dao.promoteMember("이수진", "A");
        dao.printGradeA();

        dao.deleteMemberByCustNo(3);
        dao.printMemberTotals();

        System.out.println("\n 모든 작업이 정상 종료되었습니다.");
    }
}
