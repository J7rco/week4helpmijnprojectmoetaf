const SYSTEEMROL_PATIENT = "pat"

const PATIENT_VELDEN = `
    persoon_id
    geboortedatum
    iq
    public_persoon {
        persoon_id
        titels
        initialen
        voorvoegsels
        achternaam
        voornamen
        roepnaam
        geslacht
        straat
        huisnummer
        postcode
        woonplaats
        gemeente
        emailadres
        telefoonnummer
    }
    public_woonsituaties(order_by: {datum: desc}, limit: 1) {
        datum
        woningtype
        woonomstandigheid
        woningaanpassing
        toelichting
    }
`

function haalPatientIDUitURL() {
    return haalParameterUitURL("patientID")
}

// ---------- Ophalen ----------

async function haalPatientOp(persoonid) {
    const data = await hasuraVerzoek(
        `query HaalPatientOp($id: Int!) {
            patient_by_pk(persoon_id: $id) { ${PATIENT_VELDEN} }
        }`,
        { id: naarGetalOfNull(persoonid) }
    )
    return data.patient_by_pk
}

async function toonPatientGegevens() {
    const persoonid = haalPatientIDUitURL()
    const patient = await haalPatientOp(persoonid)
    vulFormulierMetPatient(patient)
    sessionStorage.setItem("selectedPatientID", persoonid)
}

async function laadPatientGegevens() {
    const persoonid = sessionStorage.getItem("patientID")
    const patient = await haalPatientOp(persoonid)
    vulFormulierMetPatient(patient)
}

// ---------- Formulier <-> objecten ----------

function waardeVan(id) {
    return legeTekstNaarNull(document.getElementById(id).value)
}

// Gegevens voor de tabel persoon
function leesPersoonUitFormulier() {
    return {
        titels: waardeVan("inputTitels"),
        initialen: waardeVan("inputInitialen"),
        voorvoegsels: waardeVan("inputVoorvoegsels"),
        achternaam: waardeVan("inputAchternaam"),
        voornamen: waardeVan("inputVoornaam"),
        roepnaam: waardeVan("inputRoepnaam"),
        geslacht: waardeVan("inputGeslacht"),
        straat: waardeVan("inputStraat"),
        huisnummer: waardeVan("inputHuisnummer"),
        postcode: waardeVan("inputPostcode"),
        woonplaats: waardeVan("inputWoonplaats"),
        gemeente: waardeVan("inputGemeente"),
        emailadres: waardeVan("inputEmailadres"),
        telefoonnummer: waardeVan("inputTelefoonnummer")
    }
}

// Gegevens voor de tabel patient
function leesPatientUitFormulier() {
    return {
        geboortedatum: waardeVan("inputGebdat"),
        iq: naarGetalOfNull(document.getElementById("inputIQ").value)
    }
}

// Gegevens voor de tabel woonsituatie.
// Geeft null terug als er niets over de woning is ingevuld.
function leesWoonsituatieUitFormulier() {
    const woonsituatie = {
        datum: waardeVan("inputWoningdatum"),
        woningtype: waardeVan("WoningTypeCodelijst"),
        woonomstandigheid: waardeVan("WoonOmstandigheidCodelijst"),
        woningaanpassing: waardeVan("WoningAanpassingCodelijst"),
        toelichting: waardeVan("inputToelWoning")
    }

    const ietsIngevuld = Object.values(woonsituatie).some(waarde => waarde !== null)
    if (!ietsIngevuld) {
        return null
    }
    if (!woonsituatie.woningtype || !woonsituatie.woonomstandigheid || !woonsituatie.woningaanpassing) {
        throw new Error("vul bij de woonsituatie het woningtype, de omstandigheid én de aanpassing in")
    }
    // Deze twee zijn verplicht in de database; vul een standaardwaarde in als ze leeg zijn.
    if (!woonsituatie.datum) {
        woonsituatie.datum = new Date().toISOString().slice(0, 10)   // vandaag, bijv. "2026-12-02"
    }
    if (!woonsituatie.toelichting) {
        woonsituatie.toelichting = ""
    }
    return woonsituatie
}

function vulFormulierMetPatient(patient) {
    if (!patient) {
        console.error("Geen patiënt gevonden")
        return
    }
    const persoon = patient.public_persoon
    const woning = patient.public_woonsituaties[0] || {}
    const zet = (id, waarde) => { document.getElementById(id).value = waarde ?? "" }

    zet("inputTitels", persoon.titels)
    zet("inputVoornaam", persoon.voornamen)
    zet("inputInitialen", persoon.initialen)
    zet("inputRoepnaam", persoon.roepnaam)
    zet("inputVoorvoegsels", persoon.voorvoegsels)
    zet("inputAchternaam", persoon.achternaam)
    zet("inputGeslacht", persoon.geslacht ? persoon.geslacht.trim() : "")
    zet("inputStraat", persoon.straat)
    zet("inputHuisnummer", persoon.huisnummer)
    zet("inputPostcode", persoon.postcode)
    zet("inputWoonplaats", persoon.woonplaats)
    zet("inputGemeente", persoon.gemeente)
    zet("inputEmailadres", persoon.emailadres)
    zet("inputTelefoonnummer", persoon.telefoonnummer)
    zet("inputGebdat", patient.geboortedatum)
    zet("inputIQ", patient.iq)
    zet("inputWoningdatum", woning.datum)
    zet("WoningTypeCodelijst", woning.woningtype)
    zet("WoonOmstandigheidCodelijst", woning.woonomstandigheid)
    zet("WoningAanpassingCodelijst", woning.woningaanpassing)
    zet("inputToelWoning", woning.toelichting)
    zet("inputPersoonID", patient.persoon_id)
    zet("inputPatientID", patient.persoon_id)   // patiëntnummer = persoonnummer
}

// ---------- Opslaan ----------

// Maakt persoon, patient en (als ingevuld) woonsituatie aan in één verzoek.
// Lukt één deel niet, dan wordt niets opgeslagen.
async function voegPatientToeAanDatabase(persoon, patient, woonsituatie) {
    const gegevens = {
        ...patient,
        public_persoon: { data: { ...persoon, systeemrol: SYSTEEMROL_PATIENT } }
    }
    if (woonsituatie) {
        gegevens.public_woonsituaties = { data: [woonsituatie] }
    }

    const data = await hasuraVerzoek(
        `mutation VoegPatientToe($gegevens: patient_insert_input!) {
            insert_patient_one(object: $gegevens) { persoon_id }
        }`,
        { gegevens: gegevens }
    )
    return data.insert_patient_one
}

async function patientOpslaan() {
    const formulier = document.getElementById("patient-details-form")
    if (!formulier.reportValidity()) {
        return
    }
    try {
        const opgeslagen = await voegPatientToeAanDatabase(
            leesPersoonUitFormulier(),
            leesPatientUitFormulier(),
            leesWoonsituatieUitFormulier()
        )
        toonMelding("patient_new_alert", "Patiënt opgeslagen! (nummer " + opgeslagen.persoon_id + ")", "success")
        formulier.reset()
    } catch (fout) {
        toonMelding("patient_new_alert", "Patiënt kon niet worden opgeslagen: " + fout.message, "danger")
    }
}

async function wijzigPatient(persoonid, patient) {
    const data = await hasuraVerzoek(
        `mutation WijzigPatient($id: Int!, $wijzigingen: patient_set_input!) {
            update_patient_by_pk(pk_columns: {persoon_id: $id}, _set: $wijzigingen) { persoon_id }
        }`,
        { id: persoonid, wijzigingen: patient }
    )
    return data.update_patient_by_pk
}

// Een woonsituatie wordt niet overschreven maar als nieuwe regel toegevoegd,
// zodat je de geschiedenis houdt. Bij het ophalen wordt de nieuwste getoond.
async function voegWoonsituatieToe(persoonid, woonsituatie) {
    const data = await hasuraVerzoek(
        `mutation VoegWoonsituatieToe($gegevens: woonsituatie_insert_input!) {
            insert_woonsituatie_one(object: $gegevens) { woon_id }
        }`,
        { gegevens: { ...woonsituatie, persoon_id: persoonid } }
    )
    return data.insert_woonsituatie_one
}

async function wijzigingenOpslaan() {
    const persoonid = naarGetalOfNull(document.getElementById("inputPersoonID").value)
    try {
        const woonsituatie = leesWoonsituatieUitFormulier()
        await wijzigPersoon(persoonid, leesPersoonUitFormulier())
        await wijzigPatient(persoonid, leesPatientUitFormulier())
        if (woonsituatie) {
            await voegWoonsituatieToe(persoonid, woonsituatie)
        }
        toonMelding("patient_update_alert", "Wijzigingen opgeslagen!", "success")
    } catch (fout) {
        toonMelding("patient_update_alert", "Wijzigingen konden niet worden opgeslagen: " + fout.message, "danger")
    }
}

// ---------- Verwijderen ----------

// Verwijdert eerst de woonsituaties, dan de patient, dan de persoon (in één verzoek).
// Heeft de patiënt nog diagnoses of contacten, dan weigert de database dit.
async function verwijderPatient(persoonid) {
    const data = await hasuraVerzoek(
        `mutation VerwijderPatient($id: Int!) {
            delete_woonsituatie(where: {persoon_id: {_eq: $id}}) { affected_rows }
            delete_patient_by_pk(persoon_id: $id) { persoon_id }
            delete_persoon_by_pk(persoon_id: $id) { persoon_id }
        }`,
        { id: naarGetalOfNull(persoonid) }
    )
    return data.delete_patient_by_pk
}

function haalGeselecteerdePatientIDOp() {
    return sessionStorage.getItem("selectedPatientID")
}
