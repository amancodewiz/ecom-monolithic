package com.ecommerce.project.exception;

import com.ecommerce.project.payload.APIResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

//Master of all exceptions-any exception that occurs this class will handle
@RestControllerAdvice //Specialized version of controller advice Tells Spring this class will handle exceptions globally for all REST controllers.
                    // All return values will be automatically converted to JSON (no need to write @ResponseBody).
    public class MyGlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    /* This annotation tells Spring that the following method will handle all MethodArgumentNotValidException errors.
        This exception is typically thrown when:You use @Valid or @Validated on a request body parameter. And the validation (like @NotNull, @Size, etc.) fails. */
    public ResponseEntity<Map<String, String>> myMethodArgumentNotValidException(MethodArgumentNotValidException e) {
/*This method handles the exception.It takes the thrown exception e as a parameter.It returns a Map<String, String> — a key-value pair where: The key is the field name (e.g., email).
The value is the error message (e.g., Email is required).*/
        Map<String, String> response = new HashMap<>();//Initializes an empty map to collect field-specific error messages.
        e.getBindingResult().getAllErrors().forEach(err -> {
            String fieldName = ((FieldError) err).getField();
            String message = err.getDefaultMessage();
            response.put(fieldName, message);
        });
        return new ResponseEntity<Map<String,String>>(response, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<APIResponse> myResourceNotFoundException(ResourceNotFoundException e){
    String message=e.getMessage();
    APIResponse apiResponse = new APIResponse(message, false);
    return new ResponseEntity<>(apiResponse,HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(APIException.class)
    public ResponseEntity<APIResponse> myAPIException(APIException e){
        String message=e.getMessage();
        APIResponse apiResponse = new APIResponse(message, false);
        return new ResponseEntity<>(apiResponse,HttpStatus.BAD_REQUEST);
    }
}

/*e.getBindingResult() → Gets the result of binding the HTTP request data to the Java object.

.getAllErrors() → Returns a list of validation errors.

.forEach(...) → Loops through each error.

((FieldError) err).getField() → Gets the field name that caused the error.

err.getDefaultMessage() → Gets the validation message defined in the constraint (like "must not be blank").

response.put(...) → Adds the field and its error message to the response map.*/