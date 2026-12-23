package com.hms.service;

import com.hms.dao.AuditLogDao;
import com.hms.dao.DoctorDao;
import com.hms.dao.EmployeeDao;
import com.hms.model.Doctor;
import com.hms.model.Employee;
import com.hms.model.HmsException;
import com.hms.model.Role;
import com.hms.util.SessionContext;
import com.hms.util.ValidationUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class DoctorStaffService {
    private final DoctorDao doctorDao;
    private final EmployeeDao employeeDao;
    private final AuditLogDao auditLogDao;

    public DoctorStaffService() {
        this(new DoctorDao(), new EmployeeDao(), new AuditLogDao());
    }

    public DoctorStaffService(DoctorDao doctorDao, EmployeeDao employeeDao, AuditLogDao auditLogDao) {
        this.doctorDao = doctorDao;
        this.employeeDao = employeeDao;
        this.auditLogDao = auditLogDao;
    }

    public List<Doctor> listDoctors(String query) {
        return doctorDao.findAllActive(query);
    }

    public Doctor saveDoctor(Doctor d) {
        SessionContext.requireAnyRole(Role.ADMIN);
        validateDoctor(d);
        if (d.getDoctorId() == null) {
            d.setDoctorCode(doctorDao.generateNextCode());
            Doctor saved = doctorDao.create(d);
            auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                    "ADD_DOCTOR", "DOCTOR", saved.getDoctorCode(), "Added " + saved.getFullName());
            return saved;
        } else {
            doctorDao.update(d);
            auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                    "UPDATE_DOCTOR", "DOCTOR", d.getDoctorCode(), "Updated " + d.getFullName());
            return d;
        }
    }

    public void deactivateDoctor(long doctorId, String code) {
        SessionContext.requireAnyRole(Role.ADMIN);
        doctorDao.softDelete(doctorId);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "ARCHIVE_DOCTOR", "DOCTOR", code, "Deactivated doctor record");
    }

    public List<Employee> listEmployees(String query) {
        return employeeDao.findAllActive(query);
    }

    public Employee saveEmployee(Employee e) {
        SessionContext.requireAnyRole(Role.ADMIN);
        validateEmployee(e);
        if (e.getEmployeeId() == null) {
            e.setEmployeeCode(employeeDao.generateNextCode());
            Employee saved = employeeDao.create(e);
            auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                    "ADD_STAFF", "EMPLOYEE", saved.getEmployeeCode(), "Added " + saved.getFullName());
            return saved;
        } else {
            employeeDao.update(e);
            auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                    "UPDATE_STAFF", "EMPLOYEE", e.getEmployeeCode(), "Updated " + e.getFullName());
            return e;
        }
    }

    public void deactivateEmployee(long empId, String code) {
        SessionContext.requireAnyRole(Role.ADMIN);
        employeeDao.softDelete(empId);
        auditLogDao.log(SessionContext.currentUserId(), SessionContext.currentUsername(),
                "ARCHIVE_STAFF", "EMPLOYEE", code, "Deactivated staff record");
    }

    private void validateDoctor(Doctor d) {
        d.setFullName(ValidationUtil.requireNonBlank(d.getFullName(), "Doctor Name"));
        d.setNicNo(ValidationUtil.requireValidNic(d.getNicNo()));
        d.setSpecialization(ValidationUtil.requireNonBlank(d.getSpecialization(), "Specialization"));
        d.setContactNo(ValidationUtil.requireValidPhone(d.getContactNo(), "Contact Number"));
        if (!ValidationUtil.isValidEmail(d.getEmail())) {
            throw new HmsException("Invalid email address format.");
        }
        if (d.getConsultationFee() == null || d.getConsultationFee().compareTo(BigDecimal.ZERO) < 0) {
            throw new HmsException("Consultation fee must be zero or positive.");
        }
        if (d.getJoiningDate() == null) d.setJoiningDate(LocalDate.now());
        if (d.getVisitStartTime() == null || d.getVisitEndTime() == null || !d.getVisitEndTime().isAfter(d.getVisitStartTime())) {
            throw new HmsException("Visit end time must be after start time.");
        }
    }

    private void validateEmployee(Employee e) {
        e.setFullName(ValidationUtil.requireNonBlank(e.getFullName(), "Employee Name"));
        e.setNicNo(ValidationUtil.requireValidNic(e.getNicNo()));
        e.setJobRole(ValidationUtil.requireNonBlank(e.getJobRole(), "Job Role"));
        e.setDepartment(ValidationUtil.requireNonBlank(e.getDepartment(), "Department"));
        e.setContactNo(ValidationUtil.requireValidPhone(e.getContactNo(), "Contact Number"));
        if (!ValidationUtil.isValidEmail(e.getEmail())) {
            throw new HmsException("Invalid email address format.");
        }
        if (e.getJoiningDate() == null) e.setJoiningDate(LocalDate.now());
    }
}
