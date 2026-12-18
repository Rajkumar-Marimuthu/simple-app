package rojatech.simpleapp.acceptance;

import org.springframework.boot.test.context.SpringBootTest;

import io.cucumber.spring.CucumberContextConfiguration;

@CucumberContextConfiguration
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "app.security.user.username=cucumber-acceptance-user",
      "app.security.user.password=cucumber-acceptance-password"
    })
public class CucumberSpringConfiguration {}
