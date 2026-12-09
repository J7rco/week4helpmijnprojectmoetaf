function toonPatienten() {
    $.getJSON("/patient/all", function (result) {
        const patienten = Object.values(result)[0] || []
        const lijst = document.getElementById("patientenLijst")

        patienten.forEach(function (p) {
            const id = p.persoon_id

            // maakt lijst aan zodat dat op de webpagina gemaakt kan worden
            const li = document.createElement("a")
            li.className = "list-group-item list-group-item-action"
            li.href = "/html/patient.html?patientID=" + id
            li.textContent = "Patiënt " + id
            lijst.append(li)

            // Haalt naam op
            $.getJSON("/patient/get/" + id, function (detail) {
                const persoon = detail.patient_by_pk && detail.patient_by_pk.public_persoon
                if (persoon) {
                    li.textContent = (persoon.roepnaam || persoon.voornamen || "") + " " + (persoon.achternaam || "")
                }
            })
        })
    }).fail(function () {
        displayAlert("lijst_alert", "Patiënten konden niet worden geladen", "danger")
    })
}


// Bij een nieuwe patiënt is er nog geen woonsituatie
function verbergWoonsituatie() {
    $("#nieuwePatientForm .woonsituatie").hide()
}

// Gebruikt getBasicPatientObjFromForm() uit patient.js en splitst in persoon + patient
function leesNieuwePatientFormulier() {
    const f = getBasicPatientObjFromForm()
    return {
        persoon: {
            titels: f.titels, initialen: f.initialen, voorvoegsels: f.voorvoegsels,
            voornamen: f.voornamen, roepnaam: f.roepnaam, achternaam: f.achternaam,
            geslacht: f.geslacht,
            straat: f.straat, huisnummer: f.huisnummer, postcode: f.postcode,
            woonplaats: f.woonplaats, gemeente: f.gemeente,
            emailadres: f.emailadres, telefoonnummer: f.telefoonnummer
            // geen persoon_id: die maakt de database zelf aan
        },
        patient: {
            geboortedatum: f.geboortedatum,
            iq: f.iq
        }
    }
}

// Wordt aangeroepen door de Opslaan-knop in de pop-up
function nieuwePatientOpslaan(event) {
    event.preventDefault()   // voorkomt dat de pagina herlaadt

    $.ajax("/patient/insert", {
        data: JSON.stringify(leesNieuwePatientFormulier()),
        contentType: "application/json",
        dataType: "json",
        type: "POST"
    }).done(function () {
        bootstrap.Modal.getInstance(document.getElementById("nieuwePatientModal")).hide()
        document.getElementById("nieuwePatientForm").reset()
        document.getElementById("patientenLijst").innerHTML = ""
        toonPatienten()
        displayAlert("lijst_alert", "Patiënt toegevoegd!", "success")
    }).fail(function () {
        displayAlert("patient_new_alert", "Patiënt kon niet worden opgeslagen, kijk in de IntelliJ-console wat Hasura terugstuurde", "danger")
    })
}
