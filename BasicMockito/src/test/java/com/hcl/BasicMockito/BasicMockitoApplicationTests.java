package com.hcl.BasicMockito;

import com.hcl.BasicMockito.entity.Student;
import com.hcl.BasicMockito.repository.StudentRepository;
import com.hcl.BasicMockito.service.StudentService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@ExtendWith(MockitoExtension.class)
class BasicMockitoApplicationTests {
 @Mock
	StudentRepository studentRepository;
 @InjectMocks
 StudentService studentService;
	@Test
	void contextLoads() {
	}
	@Test
	public void testAddEmp(){
		Student student = new Student(20022233L, "Rahul", "rahul@123");
		when(studentRepository.save(student)).thenReturn(student);

		Student savedStudent = studentService.addStudent(student);

		assertSame(student, savedStudent);
		assertEquals(20022233L, savedStudent.getId());
		assertEquals("Rahul", savedStudent.getName());
		assertEquals("rahul@123", savedStudent.getEmail());
		verify(studentRepository).save(student);
	}

}
