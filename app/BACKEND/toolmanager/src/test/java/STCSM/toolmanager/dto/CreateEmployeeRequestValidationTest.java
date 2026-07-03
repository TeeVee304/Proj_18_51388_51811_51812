package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Employee;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreateEmployeeRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void validRequestHasNoViolations() {
        CreateEmployeeRequest req = new CreateEmployeeRequest("E100", "Ana", "Silva", Employee.Role.TECHNICIAN, false);
        assertTrue(validator.validate(req).isEmpty());
    }

    @Test
    void blankIdIsRejected() {
        CreateEmployeeRequest req = new CreateEmployeeRequest("", "Ana", "Silva", Employee.Role.TECHNICIAN, false);
        Set<ConstraintViolation<CreateEmployeeRequest>> violations = validator.validate(req);
        assertEquals(1, violations.size());
    }

    @Test
    void missingRoleIsRejected() {
        CreateEmployeeRequest req = new CreateEmployeeRequest("E100", "Ana", "Silva", null, false);
        Set<ConstraintViolation<CreateEmployeeRequest>> violations = validator.validate(req);
        assertEquals(1, violations.size());
    }
}
