
let geselecteerdeWoonID = null
let woonsituatiePersoonID = null



function laadWoonsituaties(persoonID) {
    woonsituatiePersoonID = persoonID

    $.getJSON("/woonsituatie/patient/" + encodeURIComponent(persoonID), function (result) {
        const woonsituaties = result.woonsituatie || []
        toonWoonsituaties(woonsituaties)


        if (woonsituaties.length > 0) {
            bewerkWoonsituatie(woonsituaties[0])
        } else {
            nieuweWoonsituatie()
        }
    }).fail(function () {
        displayAlert("woonsituatie_alert", "Woonsituaties konden niet worden geladen", "danger")
    })
}

function leesWoonsituatieFormulier() {
    return {
        persoon_id: woonsituatiePersoonID,
        datum: replaceEmptyStrWithNull(document.getElementById("inputWoningdatum").value),
        woningtype: replaceEmptyStrWithNull(document.getElementById("WoningTypeCodelijst").value),
        woonomstandigheid: replaceEmptyStrWithNull(document.getElementById("WoonOmstandigheidCodelijst").value),
        woningaanpassing: replaceEmptyStrWithNull(document.getElementById("WoningAanpassingCodelijst").value),
        toelichting: replaceEmptyStrWithNull(document.getElementById("inputToelWoning").value)
    }
}

function woonsituatieOpslaan() {
    const woonsituatie = leesWoonsituatieFormulier()

    if (!woonsituatie.datum) {
        displayAlert("woonsituatie_alert", "Vul een datum in bij de woonsituatie", "warning")
        return
    }

    let url = "/woonsituatie/insert"
    if (geselecteerdeWoonID !== null) {
        url = "/woonsituatie/update"
        woonsituatie.woon_id = geselecteerdeWoonID
    }

    $.ajax({
        url: url,
        type: "POST",
        contentType: "application/json",
        dataType: "json",
        data: JSON.stringify(woonsituatie)
    }).done(function () {
        displayAlert("woonsituatie_alert", "Woonsituatie opgeslagen!", "success")
        laadWoonsituaties(woonsituatiePersoonID)
    }).fail(function () {
        displayAlert("woonsituatie_alert", "Woonsituatie kon niet worden opgeslagen", "danger")
    })
}

function verwijderWoonsituatie(woonID) {
    if (!confirm("Weet je zeker dat je deze woonsituatie wilt verwijderen?")) return

    $.ajax({
        url: "/woonsituatie/delete/" + encodeURIComponent(woonID),
        type: "DELETE"
    }).done(function () {
        displayAlert("woonsituatie_alert", "Woonsituatie verwijderd", "success")
        laadWoonsituaties(woonsituatiePersoonID)
    }).fail(function () {
        displayAlert("woonsituatie_alert", "Woonsituatie kon niet worden verwijderd", "danger")
    })
}

function toonWoonsituaties(woonsituaties) {
    const tabel = document.getElementById("woonsituatiesTabel")
    tabel.innerHTML = ""

    if (woonsituaties.length === 0) {
        tabel.innerHTML = "<tr><td colspan='6' class='text-muted'>Nog geen woonsituaties</td></tr>"
        return
    }

    woonsituaties.forEach(function (w) {
        const rij = document.createElement("tr")


        const kolommen = [
            datumNL(w.datum),
            codeNaarTekst("WoningTypeCodelijst", w.woningtype),
            codeNaarTekst("WoonOmstandigheidCodelijst", w.woonomstandigheid),
            codeNaarTekst("WoningAanpassingCodelijst", w.woningaanpassing),
            w.toelichting || ""
        ]
        kolommen.forEach(function (tekst) {
            const td = document.createElement("td")
            td.textContent = tekst
            rij.append(td)
        })

        // de knoppen
        const bewerkKnop = document.createElement("button")
        bewerkKnop.type = "button"
        bewerkKnop.className = "btn btn-sm"
        bewerkKnop.textContent = "Bewerken"
        bewerkKnop.addEventListener("click", function () {
            bewerkWoonsituatie(w)
        })

        const verwijderKnop = document.createElement("button")
        verwijderKnop.type = "button"
        verwijderKnop.className = "btn btn-danger btn-sm ms-1"
        verwijderKnop.textContent = "Verwijderen"
        verwijderKnop.addEventListener("click", function () {
            verwijderWoonsituatie(w.woon_id)
        })

        const knoppen = document.createElement("td")
        knoppen.append(bewerkKnop, verwijderKnop)
        rij.append(knoppen)

        tabel.append(rij)
    })
}

function bewerkWoonsituatie(w) {
    geselecteerdeWoonID = w.woon_id

    document.getElementById("inputWoningdatum").value = w.datum || ""
    document.getElementById("WoningTypeCodelijst").value = w.woningtype ? w.woningtype.trim() : ""
    document.getElementById("WoonOmstandigheidCodelijst").value = w.woonomstandigheid ? String(w.woonomstandigheid).trim() : ""
    document.getElementById("WoningAanpassingCodelijst").value = w.woningaanpassing ? String(w.woningaanpassing).trim() : ""
    document.getElementById("inputToelWoning").value = w.toelichting || ""

    document.getElementById("woonsituatieModus").textContent =
        "Je bewerkt de woonsituatie van " + datumNL(w.datum) + ". Klik op 'Woonsituatie opslaan' om op te slaan."
}

function nieuweWoonsituatie() {
    geselecteerdeWoonID = null

    document.getElementById("inputWoningdatum").value = ""
    document.getElementById("WoningTypeCodelijst").value = ""
    document.getElementById("WoonOmstandigheidCodelijst").value = ""
    document.getElementById("WoningAanpassingCodelijst").value = ""
    document.getElementById("inputToelWoning").value = ""

    document.getElementById("woonsituatieModus").textContent =
        "Nieuwe woonsituatie: vul de velden in en klik op 'Woonsituatie opslaan'."
}

function datumNL(datum) {
    if (!datum) return ""
    return new Date(datum).toLocaleDateString("nl-NL")
}

function codeNaarTekst(lijstNaam, code) {
    if (!code) return ""
    const schoneCode = String(code).trim()
    const lijst = CODELIJSTEN[lijstNaam]
    if (lijst && lijst[schoneCode]) {
        return lijst[schoneCode]
    }
    return schoneCode
}