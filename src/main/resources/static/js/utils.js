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







function haalSessieOp(){
    return fetch("/login/sessie")
        .then(function (antwoord) { return antwoord.json() })
        .catch(function () { return { ingelogd: false } })
}



function controleerInlog(){
    const pad = window.location.pathname
    if (pad === "/" || pad.endsWith("/login.html")) return

    haalSessieOp().then(function (sessie) {
        if (!sessie.ingelogd) {
            window.location.href = "/"
            return
        }
        toonIngelogdeNaam(sessie.naam)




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







function getGeselecteerdePatientID(){
    return sessionStorage.getItem("selectedPatientID")
}


function kiesPatient(patientID){
    sessionStorage.setItem("selectedPatientID", patientID)
    return fetch("/login/patient", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ patientid: patientID })
    })
}


function openPatientPagina(patientID, pagina){
    kiesPatient(patientID).finally(function () {
        window.location.href = pagina
    })
}

document.addEventListener("DOMContentLoaded", controleerInlog)
