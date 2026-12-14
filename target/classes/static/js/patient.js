function getPatientIDFromURL(){
    return getParamFromURL("patientID")
}

function openPatientSymptoms() {
    const patientID = getPatientIDFromURL();

    if (!patientID) {
        displayAlert("patient_update_alert", "Geen patiëntnummer gevonden.", "danger");
        return;
    }

    window.location.href =
        "/html/patient_symptomen.html?patientID=" + encodeURIComponent(patientID);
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
        woningen: patient.woningdatum ? [{
            persoon_id: patient.persoonid,
            datum: patient.woningdatum,
            woningtype: patient.woningtype,
            woonomstandigheid: patient.woningomstandigheid,
            woningaanpassing: patient.woningaanpassing,
            toelichting: patient.woningtoelichting
        }] : []
    }

    return $.ajax(
        "/patient/update",
        {
            data: JSON.stringify(variables),
            contentType: "application/json",
            dataType: 'json',
            type: "POST",
            complete: function (result) {}
        }
    )
}


function showPatientDetails(){
    const patientID = getPatientIDFromURL()
    if (!patientID) return
    sessionStorage.setItem("selectedPatientID", patientID)
    if (typeof toonDiagnosesVanPatient === "function") {
        toonDiagnosesVanPatient(patientID)
    }
    getPatientInfo(patientID)
}


function fillPatientDetailsFields(patientData){
    try {
        const persoon = patientData.public_persoon
        const woning = patientData.public_woonsituaties[0] || {}   // leeg object als er geen woonsituatie is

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

        // Woonsituatie (nieuwste regel uit tabel woonsituatie)
        document.getElementById("inputWoningdatum").value = woning.datum ?? ""
        document.getElementById("WoningTypeCodelijst").value = woning.woningtype ? woning.woningtype.trim() : ""
        document.getElementById("WoonOmstandigheidCodelijst").value = woning.woonomstandigheid ? String(woning.woonomstandigheid).trim() : ""
        document.getElementById("WoningAanpassingCodelijst").value = woning.woningaanpassing ? String(woning.woningaanpassing).trim() : ""
        document.getElementById("inputToelWoning").value = woning.toelichting ?? ""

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
    }}).fail(function(){
        displayAlert("patient_update_alert", "Wijzigingen konden niet worden opgeslagen, probeer het later nog eens", "danger")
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
    window.location.href = "/html/diagnose.html?patientID=" + encodeURIComponent(patientID);
}

function  changeResult(){

}