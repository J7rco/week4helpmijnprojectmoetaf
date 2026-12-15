// Gekozen patiënt: uit de sessie (zie utils.js). Een oude link met ?patientID= werkt ook nog.
function getPatientIDFromURL(){
    return getParamFromURL("patientID") || getGeselecteerdePatientID()
}

function openPatientSymptoms() {
    const patientID = getPatientIDFromURL();

    if (!patientID) {
        displayAlert("patient_update_alert", "Geen patiëntnummer gevonden.", "danger");
        return;
    }

    openPatientPagina(patientID, "/symptomen");
}

function openPatientContacten() {
    const patientID = getPatientIDFromURL();

    if (!patientID) {
        displayAlert("patient_update_alert", "Geen patiëntnummer gevonden.", "danger");
        return;
    }

    openPatientPagina(patientID, "/contacten");
}

function deletePatientCall(patientID){
    return $.ajax(
        "/patient/delete/" + patientID,
        {
            dataType: "json",
            type: "DELETE",
            complete: function(result){
            }
        }
    )
}


function callInsertPatient(patient){
    return $.ajax(
        "/patient/insert",
        {
            data: JSON.stringify(patient),
            contentType: "application/json",
            dataType: 'json',
            type: "POST",
            complete: function (result) {}
        }
    )
}

function insertPatient(){
    const patient = getBasicPatientObjFromForm()
    try{
        callInsertPatient(patient).then(data => insertBehandelCombinatie(data.insert_patient.returning[0].persoonid, getArtsId())).then(function(data){
            if (data.responseText !== "FAIL" && data.insert_artsbehandeltpatient.affected_rows === 1){
                displayAlert("patient_new_alert", "Patiënt opgeslagen!", "success")
                window.location.href = "/patients"
            } else {
                displayAlert("patient_new_alert", "Patiënt kon niet worden opgeslagen, probleer het later nog eens", "danger")
            }
        })
    } catch {
        displayAlert("patient_new_alert", "Patiënt kon niet worden opgeslagen, probleer het later nog eens", "danger")
    }

}

function getBasicPatientObjFromForm(){
    return {
        "titels": replaceEmptyStrWithNull(document.getElementById("inputTitels").value),
        "initialen": replaceEmptyStrWithNull(document.getElementById("inputInitialen").value),
        "voorvoegsels": replaceEmptyStrWithNull(document.getElementById("inputVoorvoegsels").value),
        "achternaam": replaceEmptyStrWithNull(document.getElementById("inputAchternaam").value),
        "voornamen": replaceEmptyStrWithNull(document.getElementById("inputVoornaam").value),
        "roepnaam": replaceEmptyStrWithNull(document.getElementById("inputRoepnaam").value),
        "geslacht": replaceEmptyStrWithNull(document.getElementById("inputGeslacht").value),
        "geboortedatum": replaceEmptyStrWithNull(document.getElementById("inputGebdat").value),
        "straat":replaceEmptyStrWithNull(document.getElementById("inputStraat").value),
        "postcode":replaceEmptyStrWithNull(document.getElementById("inputPostcode").value),
        "huisnummer":replaceEmptyStrWithNull(document.getElementById("inputHuisnummer").value),
        "woonplaats":replaceEmptyStrWithNull(document.getElementById("inputWoonplaats").value),
        "gemeente":replaceEmptyStrWithNull(document.getElementById("inputGemeente").value),
        "emailadres":replaceEmptyStrWithNull(document.getElementById("inputEmailadres").value),
        "telefoonnummer":replaceEmptyStrWithNull(document.getElementById("inputTelefoonnummer").value),
        "woningdatum":replaceEmptyStrWithNull(document.getElementById("inputWoningdatum").value),
        "woningtype":replaceEmptyStrWithNull(document.getElementById("WoningTypeCodelijst").value),
        "woningomstandigheid":replaceEmptyStrWithNull(document.getElementById("WoonOmstandigheidCodelijst").value),
        "woningaanpassing":replaceEmptyStrWithNull(document.getElementById("WoningAanpassingCodelijst").value),
        "woningtoelichting":replaceEmptyStrWithNull(document.getElementById("inputToelWoning").value),
        "iq":parseInt(document.getElementById("inputIQ").value) || null,
        "persoonid":parseInt(document.getElementById("inputPersoonID").value),

    }
}

function updatePatient(patient){
    const variables = {
        id: patient.persoonid,
        persoon: {
            titels: patient.titels,
            initialen: patient.initialen,
            voorvoegsels: patient.voorvoegsels,
            achternaam: patient.achternaam,
            voornamen: patient.voornamen,
            roepnaam: patient.roepnaam,
            geslacht: patient.geslacht,
            straat: patient.straat,
            postcode: patient.postcode,
            huisnummer: patient.huisnummer,
            woonplaats: patient.woonplaats,
            gemeente: patient.gemeente,
            emailadres: patient.emailadres,
            telefoonnummer: patient.telefoonnummer
        },
        patient: {
            geboortedatum: patient.geboortedatum,
            iq: patient.iq
        },
        // Woonsituaties hebben een eigen CRUD-flow; deze lege lijst voldoet aan de
        // verplichte Hasura-variabele zonder bestaande woonsituaties te overschrijven.
        woningen: []
        // Woonsituaties worden apart opgeslagen (zie woonsituatie.js en WoonsituatieController.java)
    }

    return $.ajax(
        "/patient/update",
        {
            data: JSON.stringify(variables),
            contentType: "application/json",
            type: "POST",
            complete: function (result) {}
        }
    )
}


function showPatientDetails(){
    const patientID = getPatientIDFromURL()
    if (!patientID) {
        window.location.href = "/patients"     // geen patiënt gekozen: terug naar de lijst
        return
    }
    // kwam je binnen via een oude link met ?patientID=, zet hem dan ook in de sessie
    if (getParamFromURL("patientID")) {
        kiesPatient(patientID)
    }
    if (typeof toonDiagnosesVanPatient === "function") {
        toonDiagnosesVanPatient(patientID)
    }
    getPatientInfo(patientID)
}


function fillPatientDetailsFields(patientData){
    try {
        const persoon = patientData.public_persoon

        // Persoonsgegevens (tabel persoon)
        document.getElementById("inputTitels").value = persoon.titels
        document.getElementById("inputVoornaam").value = persoon.voornamen
        document.getElementById("inputInitialen").value = persoon.initialen
        document.getElementById("inputRoepnaam").value = persoon.roepnaam
        document.getElementById("inputVoorvoegsels").value = persoon.voorvoegsels
        document.getElementById("inputAchternaam").value = persoon.achternaam
        document.getElementById("inputGeslacht").value = persoon.geslacht ? persoon.geslacht.trim() : ""
        document.getElementById("inputStraat").value = persoon.straat
        document.getElementById("inputHuisnummer").value = persoon.huisnummer
        document.getElementById("inputPostcode").value = persoon.postcode
        document.getElementById("inputWoonplaats").value = persoon.woonplaats
        document.getElementById("inputGemeente").value = persoon.gemeente
        document.getElementById("inputEmailadres").value = persoon.emailadres
        document.getElementById("inputTelefoonnummer").value = persoon.telefoonnummer

        // Patiëntgegevens (tabel patient)
        document.getElementById("inputGebdat").value = patientData.geboortedatum
        document.getElementById("inputIQ").value = patientData.iq

        // Woonsituaties apart ophalen (CRUD in woonsituatie.js)
        if (typeof laadWoonsituaties === "function") {
            laadWoonsituaties(persoon.persoon_id)
        }

        // Verborgen ID-velden persoonnummer)
        document.getElementById("inputPersoonID").value = persoon.persoon_id
    }
    catch (error) {
        console.error("Velden invullen mislukt:", error)
    }
}
function getPatientInfo(patientID){
    return $.getJSON("/patient/get/" + patientID, {}, function(result){
        fillPatientDetailsFields(result.patient_by_pk);
        return result.patient_by_pk;
    })
}

function getSelectedPatientId(){
    return sessionStorage.getItem("selectedPatientID")
}

function savePatientAccountChanges(){
    let patient = getBasicPatientObjFromForm()
    patient["persoonid"] = parseInt(document.getElementById("inputPersoonID").value)

    updatePatient(patient).done(function(){{
        displayAlert("patient_update_alert", "Wijzigingen opgeslagen!", "success")
        window.location.reload()
    }}).fail(function(xhr, textStatus, errorThrown){
        const detail = xhr.responseText
            || ["HTTP " + xhr.status, xhr.statusText, textStatus, errorThrown].filter(Boolean).join(" · ")
        displayAlert("patient_update_alert", "Wijzigingen konden niet worden opgeslagen: " + detail, "danger")
    })
}

function loadPatientDetails(){
    const patientID = sessionStorage.getItem("patientID")
    $.getJSON("/patient/get/" + patientID, {}, function(result){
        fillPatientDetailsFields(result.patient[0])
    })
}

function openNieuweDiagnose() {
    const patientID = getPatientIDFromURL();
    if (!patientID) {
        displayAlert("patient_update_alert", "Geen patiëntnummer gevonden.", "danger");
        return;
    }
    sessionStorage.removeItem("selectedDiagnoseID")   // nieuwe diagnose, dus geen bestaande geselecteerd
    openPatientPagina(patientID, "/diagnose");
}

function  changeResult(){

}
