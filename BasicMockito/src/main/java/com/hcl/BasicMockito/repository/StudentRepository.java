package com.hcl.BasicMockito.repository;

import com.hcl.BasicMockito.entity.Student;

import java.util.Optional;

public interface StudentRepository {
    Student save(Student student);
    Optional<Student> existsByEmail(String email);
    boolean deleteById(Long id);
}
