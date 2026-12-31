package br.com.fiap.restaurant.shared.exceptions;

public class InvalidInputException extends RuntimeException{
    public InvalidInputException (String message) {
        super(message);
    }
}
