package com.ljh;

import com.ljh.dao.EmpDAO;

public class Main {
    public static void main(String[] args) {

        EmpDAO dao = new EmpDAO();

        dao.createTable();
        dao.insertSamples();

        dao.selectDevDept();
        dao.selectHighSalary();

        dao.updateLee();
        dao.deleteEmpNo1();

        dao.countByDept();

    }
}
