function toonPatienten() {
    $.getJSON("/patient/all", function (result) {
        const patienten = Object.values(result)[0] || []
        const lijst = document.getElementById("patientenLijst")

        patienten.forEach(function (p) {
            const id = p.persoon_id


            const li = document.createElement("li")
            li.className = "list-group-item d-flex justify-content-between align-items-center"

            const link = document.createElement("a")
            link.className = "text-decoration-none"
            link.href = "/patientDetails"
            link.addEventListener("click", function (event) {
                event.preventDefault()
                openPatientPagina(id, "/patientDetails")
            })
            link.textContent = "Patient " + id

            const verwijderKnop = document.createElement("button")
            verwijderKnop.type = "button"
            verwijderKnop.className = "btn btn-danger btn-sm"
            verwijderKnop.textContent = "Verwijderen"
            verwijderKnop.addEventListener("click", function () {
                verwijderPatient(id)
            })

            li.append(link, verwijderKnop)
            lijst.append(li)

            $.getJSON("/patient/get/" + id, function (detail) {
                const patient = detail.patient_by_pk
                const persoon = patient && patient.public_persoon
                if (!persoon) return

                const naam = [persoon.voornamen || persoon.roepnaam, persoon.voorvoegsels, persoon.achternaam]
                    .filter(Boolean)
                    .join(" ")

                const geboortedatum = patient.geboortedatum
                    ? new Date(patient.geboortedatum).toLocaleDateString("nl-NL")
                    : ""

                link.textContent = naam + " · " + geboortedatum + " · " + (persoon.geslacht || "")
            })
        })
    }).fail(function () {
        displayAlert("lijst_alert", "Patiënten konden niet worden geladen", "danger")
    })
}



function verwijderPatient(id) {
    if (!confirm("Weet je zeker dat je deze patient wilt verwijderen?")) return

    $.ajax({
        url: "/patient/delete/" + encodeURIComponent(id),
        type: "DELETE"
    }).done(function () {
        document.getElementById("patientenLijst").innerHTML = ""
        toonPatienten()
        displayAlert("lijst_alert", "Patient verwijderd.", "success")
    }).fail(function () {
        displayAlert("lijst_alert", "Patient kon niet worden verwijderd.", "danger")
    })
}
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

        },
        patient: {
            geboortedatum: f.geboortedatum,
            iq: f.iq
        }
    }
}


function nieuwePatientOpslaan(event) {
    event.preventDefault()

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
    }).fail(function (result) {
        const fout = result.responseText || "Onbekende fout"
        displayAlert("patient_new_alert", "Patiënt kon niet worden opgeslagen: " + fout, "danger")
    })
}
