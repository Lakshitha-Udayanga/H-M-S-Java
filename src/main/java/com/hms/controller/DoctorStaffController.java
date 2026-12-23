package com.hms.controller;

import com.hms.model.Doctor;
import com.hms.model.Employee;
import com.hms.service.DoctorStaffService;

import java.util.List;

public class DoctorStaffController {
    private final DoctorStaffService service;

    public DoctorStaffController(DoctorStaffService service) {
        this.service = service;
    }

    public List<Doctor> listDoctors(String query) {
        return service.listDoctors(query);
    }

    public Doctor saveDoctor(Doctor d) {
        return service.saveDoctor(d);
    }

    public void archiveDoctor(Doctor d) {
        service.deactivateDoctor(d.getDoctorId(), d.getDoctorCode());
    }

    public List<Employee> listEmployees(String query) {
        return service.listEmployees(query);
    }

    public Employee saveEmployee(Employee e) {
        return service.saveEmployee(e);
    }

    public void archiveEmployee(Employee e) {
        service.deactivateEmployee(e.getEmployeeId(), e.getEmployeeCode());
    }
}
