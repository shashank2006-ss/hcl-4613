package com.hcl.BasicMockito.service;

import com.hcl.BasicMockito.entity.Student;
import com.hcl.BasicMockito.repository.StudentRepository;

public class StudentService {
    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public Student addStudent(Student student) {
        return studentRepository.save(student);
    }
}
