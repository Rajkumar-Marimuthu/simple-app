package rojatech.simpleapp.customer.api;

import java.lang.reflect.Type;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

import rojatech.simpleapp.api.generated.model.CreateCustomerRequest;

@ControllerAdvice
public class CustomerRequestNormalizationAdvice extends RequestBodyAdviceAdapter {

  @Override
  public boolean supports(
      MethodParameter methodParameter,
      Type targetType,
      Class<? extends HttpMessageConverter<?>> converterType) {
    return CreateCustomerRequest.class.equals(methodParameter.getParameterType());
  }

  @Override
  public Object afterBodyRead(
      Object body,
      HttpInputMessage inputMessage,
      MethodParameter parameter,
      Type targetType,
      Class<? extends HttpMessageConverter<?>> converterType) {
    CreateCustomerRequest request = (CreateCustomerRequest) body;
    if (request.getName() != null) {
      request.setName(request.getName().trim());
    }
    if (request.getEmail() != null) {
      request.setEmail(request.getEmail().trim());
    }
    return request;
  }
}
