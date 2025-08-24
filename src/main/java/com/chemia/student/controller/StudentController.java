package com.chemia.student.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.chemia.student.entity.Student;
import com.chemia.student.service.StudentService;

import java.util.Optional;

@RestController
@RequestMapping("/api/students")
@CrossOrigin(origins = "http://localhost:4200") // allow Angular frontend
public class StudentController {

    @Autowired
    private StudentService studentService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // ✅ Get Student by Email (for dashboard)
    @GetMapping("/email/{email:.+}")
    public ResponseEntity<?> getStudentByEmail(@PathVariable String email) {
        try {
            // Trim in case frontend sends spaces
            String cleanEmail = email.trim();
            System.out.println("➡️ Received request for student with email: " + cleanEmail);

            return studentService.getStudentByEmail(cleanEmail)
                    .map(student -> {
                        System.out.println("✅ Found student: " + student.getName() + " | " + student.getEmail());

                        // 🚨 Hide password before sending response
                        student.setPassword(null);

                        return ResponseEntity.ok(student);
                    })
                    .orElseGet(() -> {
                        System.out.println("❌ Student not found for email: " + cleanEmail);
                        return ResponseEntity.notFound().build();
                    });
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Error fetching student: " + e.getMessage());
        }
    }

    // ✅ Student Registration
    @PostMapping("/register")
    public ResponseEntity<?> registerStudent(@RequestBody Student student) {
        try {
            Student savedStudent = studentService.registerStudent(student);

            // Hide password in response
            savedStudent.setPassword(null);

            return ResponseEntity.ok(savedStudent);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error registering student: " + e.getMessage());
        }
    }

    // ✅ Student Update Own Info
    @PutMapping("/update")
    public ResponseEntity<?> updateStudent(@RequestBody Student student) {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            System.out.println("➡️ Authenticated user email from SecurityContext: " + email);

            Optional<Student> existingStudent = studentService.getStudentByEmail(email);

            if (existingStudent.isPresent()) {
                student.setId(existingStudent.get().getId());
                student.setEmail(email); // Keep original email
                student.setRole(existingStudent.get().getRole()); // Keep original role

                if (student.getPassword() == null || student.getPassword().isEmpty()) {
                    student.setPassword(existingStudent.get().getPassword());
                } else {
                    student.setPassword(passwordEncoder.encode(student.getPassword()));
                }

                Student updatedStudent = studentService.saveStudent(student);

                // Hide password
                updatedStudent.setPassword(null);

                System.out.println("✅ Updated student profile: " + updatedStudent.getEmail());
                return ResponseEntity.ok(updatedStudent);
            }

            System.out.println("❌ No existing student found for email: " + email);
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body("Error updating student: " + e.getMessage());
        }
    }
}
