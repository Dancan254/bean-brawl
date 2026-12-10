package com.yourjavaguy.beanbrawl.error;

import com.yourjavaguy.beanbrawl.web.page.ErrorPage;

import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** One error shape: a ProblemDetail for API clients, the same problem as a page for browsers. */
@ControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(exception = BeanBrawlException.class, produces = MediaType.TEXT_HTML_VALUE)
    ModelAndView page(BeanBrawlException exception) {
        var status = exception.status();
        var view = new ModelAndView(ErrorPage.errorView(status.value(), status.getReasonPhrase(), exception.getMessage()));
        view.setStatus(status);
        return view;
    }

    @ExceptionHandler(BeanBrawlException.class)
    ResponseEntity<ProblemDetail> problem(BeanBrawlException exception) {
        var problem = ProblemDetail.forStatusAndDetail(exception.status(), exception.getMessage());
        problem.setTitle(exception.status().getReasonPhrase());
        return ResponseEntity.status(exception.status()).body(problem);
    }

}
