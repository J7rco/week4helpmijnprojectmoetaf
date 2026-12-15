package org.examples.startcode_v2.controllers;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;


@Controller
@RequestMapping("/")
public class Webcontroller {

    @GetMapping("")
    public String login() {
        return "forward:/html/login.html";
    }

    @GetMapping("home")
    public String home(HttpSession sessie) {
        return redirectIfUnauthorized(sessie, "forward:/html/patientlijst.html");
    }

    @GetMapping("patients")
    public String patients(HttpSession sessie) {
        return redirectIfUnauthorized(sessie, "forward:/html/patientlijst.html");
    }

    @GetMapping("patientDetails")
    public String getPatientDetails(HttpSession sessie) {
        return redirectIfNoPatient(sessie, "forward:/html/patient.html");
    }

    @GetMapping("symptomen")
    public String getSymptomen(HttpSession sessie) {
        return redirectIfNoPatient(sessie, "forward:/html/patient_symptomen.html");
    }

    @GetMapping("contacten")
    public String getContacten(HttpSession sessie) {
        return redirectIfNoPatient(sessie, "forward:/html/contact.html");
    }

    @GetMapping("diagnose")
    public String getDiagnose(HttpSession sessie) {
        return redirectIfNoPatient(sessie, "forward:/html/diagnose.html");
    }

    @GetMapping("logout")
    public String logout(HttpSession sessie) {
        sessie.invalidate();   // alles in de sessie weg
        return "redirect:/";
    }

    private String redirectIfNoPatient(HttpSession sessie, String pagina) {
        if (sessie.getAttribute(LoginController.SESSIE_ZORGVERLENER) == null) {
            return "redirect:/";
        }
        if (sessie.getAttribute(LoginController.SESSIE_PATIENT) == null) {
            return "redirect:/patients";
        }
        return pagina;
    }

    private String redirectIfUnauthorized(HttpSession sessie, String pagina) {
        if (sessie.getAttribute(LoginController.SESSIE_ZORGVERLENER) == null) {
            return "redirect:/";
        }
        return pagina;
    }
}
