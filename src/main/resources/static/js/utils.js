function replaceEmptyStrWithNull(input){
    if (input === "" || input === '') {
        return null
    }
    return input
}

function displayAlert(divID, message, type){
    const alertPlaceholder = document.getElementById(divID)
    const wrapper = document.createElement('div')
    wrapper.innerHTML = [
        `<div class="alert alert-${type} alert-dismissible" role="alert">`,
        `   <div>${message}</div>`,
        '   <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>',
        '</div>'
    ].join('')

    alertPlaceholder.append(wrapper)
}

function hideModal(){
    document.getElementById("deletePatientModal").hide()
}

function getParamFromURL(param){
    let params = new URLSearchParams(document.location.search)
    return params.get(param)
}

function logout(){
    sessionStorage.removeItem("artsID")
    sessionStorage.removeItem("persoonID")
    sessionStorage.removeItem("selectedPatientID")
    window.location.href = "/logout"
}


// ===================== Inlogcontrole =====================
// De server onthoudt wie er ingelogd is (LoginController.java, /login/sessie).

// Vraagt aan de server wie er ingelogd is.
// Geeft bijv. {ingelogd: true, persoonid: 4, naam: "Anna Arts", patientid: null}
function haalSessieOp(){
    return fetch("/login/sessie")
        .then(function (antwoord) { return antwoord.json() })
        .catch(function () { return { ingelogd: false } })
}

// Op elke pagina behalve de inlogpagina: niet ingelogd? -> naar de inlogpagina (/).
// Wel ingelogd? -> naam van de zorgverlener in de navigatiebalk zetten.
function controleerInlog(){
    const pad = window.location.pathname
    if (pad === "/" || pad.endsWith("/login.html")) return

    haalSessieOp().then(function (sessie) {
        if (!sessie.ingelogd) {
            window.location.href = "/"
            return
        }
        toonIngelogdeNaam(sessie.naam)

        // De server is leidend voor de gekozen patiënt. Wijkt sessionStorage af (bijv. in een
        // nieuw tabblad), neem dan die van de server over en laad de pagina opnieuw.
        // (Niet bij een oude link met ?patientID=: dan wint de URL, zie showPatientDetails in patient.js.)
        if (sessie.patientid !== null && !getParamFromURL("patientID")
                && String(sessie.patientid) !== getGeselecteerdePatientID()) {
            sessionStorage.setItem("selectedPatientID", sessie.patientid)
            window.location.reload()
        }
    })
}

function toonIngelogdeNaam(naam){
    const nav = document.querySelector(".navbar")
    if (!nav || document.getElementById("ingelogdeNaam")) return
    const tekst = document.createElement("span")
    tekst.id = "ingelogdeNaam"
    tekst.className = "navbar-text ms-auto me-3"
    tekst.textContent = "Ingelogd als " + naam
    nav.append(tekst)
}

// ===================== Gekozen patiënt =====================
// De URL bevat geen patiëntnummer meer (bijv. /patientDetails in plaats van patient.html?patientID=1).
// Welke patiënt je bekijkt, staat in de sessie op de server (LoginController, /login/patient)
// en in sessionStorage onder "selectedPatientID" (zoals bij de docent), zodat elke pagina het
// meteen kan uitlezen.

function getGeselecteerdePatientID(){
    return sessionStorage.getItem("selectedPatientID")
}

// Patiënt kiezen: bewaar hem in de sessie (server + sessionStorage)
function kiesPatient(patientID){
    sessionStorage.setItem("selectedPatientID", patientID)
    return fetch("/login/patient", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ patientid: patientID })
    })
}

// Patiënt kiezen en naar een pagina gaan, bijv. openPatientPagina(1, "/patientDetails")
function openPatientPagina(patientID, pagina){
    kiesPatient(patientID).finally(function () {
        window.location.href = pagina
    })
}

document.addEventListener("DOMContentLoaded", controleerInlog)
