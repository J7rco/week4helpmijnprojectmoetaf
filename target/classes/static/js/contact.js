// Contacten van een patiënt: ophalen, toevoegen, wijzigen en verwijderen
// Praat met ContactController.java (/contact/...)

// Codelijsten uit de zib Contact v7.0 (https://www.zibs.nl/wiki/Contact-v7.0(2024NL))
// In de database komt de code, op het scherm de naam. Verouderde (DEPRECATED) codes zijn weggelaten.
const CONTACT_CODELIJSTEN = {
    inputContactType: {
        "225390008": "Triage",
        "105251000146109": "1e poliklinisch consult",
        "93881000146109": "Poliklinisch vervolgconsult",
        "180191000146100": "Poliklinisch intercollegiaal consult",
        "86181006": "Klinische contact",
        "24882007": "Klinisch intercollegiaal consult",
        "180211000146101": "Meekijkconsult",
        "182770003": "Preoperatieve screening",
        "439708006": "Huisbezoek",
        "4525004": "SEH bezoek",
        "715537001": "Ambulance contact",
        "715540001": "Traumaheli contact",
        "180221000146106": "Praktijkbezoek",
        "OTH": "Anders"
    },
    inputContactVorm: {
        "180231000146108": "Fysiek",
        "185316007": "Op afstand",
        "185317003": "Telefonisch",
        "719410009": "Video",
        "448337001": "Digitaal tekstueel",
        "OTH": "Anders"
    },
    inputAanleiding: {
        "185349003": "Controle",
        "185387006": "Intake",
        "20135006": "Screening",
        "409063005": "Adviesgesprek",
        "77406008": "Second opinion",
        "223487003": "Bespreken beleid",
        "185346005": "Verandering klachten",
        "281036007": "Follow-up",
        "409073007": "Voorlichting/Instructie",
        "110465008": "Wetenschappelijk onderzoek",
        "410140003": "Nagesprek",
        "180201000146103": "Acuut probleem",
        "225351009": "Verzorging/verpleging",
        "180311000146105": "Waken",
        "370851004": "Bespreken uitslagen/metingen",
        "OTH": "Anders"
    }
}

let geselecteerdContactID = null   // welk contact staat in het formulier (null = nieuw)


// Gekozen patiënt uit de sessie (zie utils.js); een oude link met ?patientID= werkt ook nog
function getContactPatientID() {
    return getParamFromURL("patientID") || getGeselecteerdePatientID()
}


// Wordt aangeroepen als de pagina geladen is (onload in contact.html)
function laadContactPagina() {
    const patientID = getContactPatientID()
    if (!patientID) {
        displayAlert("contact_alert", "Geen patiënt gekozen. Open deze pagina via de patiënt.", "danger")
        return
    }

    // knop "Terug naar patiënt" naar de juiste patiënt laten gaan
    document.getElementById("terugNaarPatient").href = "/patientDetails"

    vulContactKeuzelijsten()
    laadContacten()
    nieuwContact()
}


// Haalt alle contacten van de patiënt op en zet ze in de lijst
function laadContacten() {
    $.getJSON("/contact/patient/" + encodeURIComponent(getContactPatientID()), function (result) {
        const contacten = Object.values(result)[0] || []
        toonContacten(contacten)
    }).fail(function () {
        displayAlert("contact_alert", "Contacten konden niet worden geladen", "danger")
    })
}


// Zet alle contacten in de lijst
function toonContacten(contacten) {
    const lijst = document.getElementById("patientContact")
    lijst.innerHTML = ""

    if (contacten.length === 0) {
        lijst.innerHTML = "<li class='list-group-item text-muted'>Nog geen contacten</li>"
        return
    }

    // nieuwste bovenaan
    contacten.sort(function (a, b) {
        return String(b.datum_tijd).localeCompare(String(a.datum_tijd))
    })

    contacten.forEach(function (c) {
        const li = document.createElement("li")
        li.className = "list-group-item"

        const tekst = document.createElement("div")
        const titel = document.createElement("b")
        titel.textContent = datumTijdNL(c.datum_tijd) + " · " + contactCodeNaarTekst("inputContactType", c.contact_type) + " · " + contactCodeNaarTekst("inputContactVorm", c.contact_vorm)
        const uitleg = document.createElement("div")
        uitleg.className = "small text-muted"
        uitleg.textContent = contactCodeNaarTekst("inputAanleiding", c.aanleiding_contact)
        tekst.append(titel, uitleg)

        const bewerkKnop = document.createElement("button")
        bewerkKnop.type = "button"
        bewerkKnop.className = "btn btn-sm"
        bewerkKnop.textContent = "Bewerken"
        bewerkKnop.addEventListener("click", function () {
            bewerkContact(c)
        })

        const verwijderKnop = document.createElement("button")
        verwijderKnop.type = "button"
        verwijderKnop.className = "btn btn-danger btn-sm ms-1"
        verwijderKnop.textContent = "Verwijderen"
        verwijderKnop.addEventListener("click", function () {
            verwijderContact(c.contact_id)
        })

        const verrichtingenKnop = document.createElement("button")
        verrichtingenKnop.type = "button"
        verrichtingenKnop.className = "btn btn-sm btn-outline-primary ms-1"
        verrichtingenKnop.textContent = "Verrichtingen tonen"

        const knoppen = document.createElement("div")
        knoppen.className = "d-flex flex-wrap justify-content-end"
        knoppen.append(bewerkKnop, verwijderKnop, verrichtingenKnop)

        const kop = document.createElement("div")
        kop.className = "d-flex justify-content-between align-items-center gap-3"
        kop.append(tekst, knoppen)

        const paneel = document.createElement("div")
        paneel.className = "mt-3"
        paneel.hidden = true
        const paneelKop = document.createElement("div")
        paneelKop.className = "d-flex justify-content-between align-items-center mb-2"
        const paneelTitel = document.createElement("h3")
        paneelTitel.className = "h6 mb-0"
        paneelTitel.textContent = "Verrichtingen"
        const toevoegen = document.createElement("button")
        toevoegen.type = "button"
        toevoegen.className = "btn btn-sm btn-outline-primary"
        toevoegen.textContent = "Verrichting toevoegen"
        toevoegen.addEventListener("click", function () {
            bewerkContact(c)
            const veld = document.getElementById("inputVerrichtingType")
            veld.scrollIntoView({ behavior: "smooth", block: "center" })
            veld.focus()
        })
        paneelKop.append(paneelTitel, toevoegen)
        const verrichtingenLijst = document.createElement("ul")
        verrichtingenLijst.className = "list-group"
        paneel.append(paneelKop, verrichtingenLijst)

        verrichtingenKnop.addEventListener("click", function () {
            paneel.hidden = !paneel.hidden
            verrichtingenKnop.textContent = paneel.hidden
                ? "Verrichtingen tonen" : "Verrichtingen verbergen"
            if (!paneel.hidden && verrichtingenLijst.dataset.loaded !== "true") {
                laadVerrichtingen(c.contact_id, verrichtingenLijst)
            }
        })

        li.append(kop, paneel)
        lijst.append(li)
    })
}


// Leest het formulier uit. De patiënt komt uit de sessie; de zorgverlener vult de server zelf in
// (de ingelogde zorgverlener, zie ContactController.insertContact).
function toonContactAPIError(xhr, fallback) {
    const alert = document.createElement("div")
    alert.className = "alert alert-danger alert-dismissible"
    alert.setAttribute("role", "alert")
    const message = document.createElement("div")
    message.textContent = xhr.responseText || fallback
    const close = document.createElement("button")
    close.type = "button"
    close.className = "btn-close"
    close.setAttribute("data-bs-dismiss", "alert")
    close.setAttribute("aria-label", "Sluiten")
    alert.append(message, close)
    document.getElementById("contact_alert").appendChild(alert)
}

function laadVerrichtingen(contactID, lijst) {
    lijst.dataset.loaded = "false"
    lijst.replaceChildren()
    $.getJSON("/contact/verrichtingen/" + encodeURIComponent(contactID))
        .done(function (response) {
            const data = response.data || response
            const verrichtingen = data.verrichting || []
            lijst.dataset.loaded = "true"
            if (verrichtingen.length === 0) {
                const leeg = document.createElement("li")
                leeg.className = "list-group-item text-muted"
                leeg.textContent = "Geen verrichtingen bij dit contact."
                lijst.appendChild(leeg)
                return
            }
            verrichtingen.forEach(function (verrichting) {
                toonVerrichting(verrichting, contactID, lijst)
            })
        })
        .fail(function (xhr) {
            toonContactAPIError(xhr, "Verrichtingen konden niet worden geladen.")
        })
}

function toonVerrichting(verrichting, contactID, lijst) {
    const item = document.createElement("li")
    item.className = "list-group-item"
    const rij = document.createElement("div")
    rij.className = "d-flex justify-content-between align-items-start gap-3"
    const details = document.createElement("div")
    details.className = "flex-grow-1"
    const type = document.createElement("div")
    type.className = "fw-semibold"
    type.textContent = verrichting.verrichtingtype || "Verrichting"
    if (/^\d+$/.test(String(verrichting.verrichtingtype || ""))) {
        $.getJSON("/snomed/searchConcept/" + encodeURIComponent(verrichting.verrichtingtype))
            .done(function (concept) {
                type.textContent = preferredSnomedTerm(concept) || verrichting.verrichtingtype
            })
    }
    const datums = document.createElement("div")
    datums.className = "small"
    datums.textContent = "Start: " + (verrichting.verrichting_startdatum || "-")
        + " · Eind: " + (verrichting.verrichting_einddatum || "-")
    const toelichting = document.createElement("div")
    toelichting.className = "small text-muted"
    toelichting.textContent = verrichting.verrichting_toelichting || ""
    details.append(type, datums, toelichting)

    const acties = document.createElement("div")
    acties.className = "d-flex gap-2 flex-shrink-0"
    const aanpassen = document.createElement("button")
    aanpassen.type = "button"
    aanpassen.className = "btn btn-sm btn-outline-primary"
    aanpassen.textContent = "Aanpassen"
    const verwijderen = document.createElement("button")
    verwijderen.type = "button"
    verwijderen.className = "btn btn-sm btn-outline-danger"
    verwijderen.textContent = "Verwijderen"
    verwijderen.addEventListener("click", function () {
        verwijderVerrichting(verrichting, contactID, lijst, verwijderen)
    })
    acties.append(aanpassen, verwijderen)
    rij.append(details, acties)

    const editor = document.createElement("form")
    editor.className = "row g-2 mt-2"
    editor.hidden = true
    const typeVeld = maakVerrichtingTypeSelector(verrichting.verrichtingtype)
    const startVeld = maakVerrichtingBewerkveld("Startdatum", "startdatum", verrichting.verrichting_startdatum, "date")
    const eindVeld = maakVerrichtingBewerkveld("Einddatum", "einddatum", verrichting.verrichting_einddatum, "date")
    const toelichtingVeld = maakVerrichtingBewerkveld(
        "Toelichting", "toelichting", verrichting.verrichting_toelichting, "textarea")
    typeVeld.wrapper.className = "col-12"
    startVeld.wrapper.className = "col-md-6"
    eindVeld.wrapper.className = "col-md-6"
    toelichtingVeld.wrapper.className = "col-12"
    const editorActies = document.createElement("div")
    editorActies.className = "col-12 d-flex gap-2"
    const opslaan = document.createElement("button")
    opslaan.type = "submit"
    opslaan.className = "btn btn-sm btn-primary"
    opslaan.textContent = "Opslaan"
    const annuleren = document.createElement("button")
    annuleren.type = "button"
    annuleren.className = "btn btn-sm btn-secondary"
    annuleren.textContent = "Annuleren"
    annuleren.addEventListener("click", function () {
        editor.hidden = true
        aanpassen.focus()
    })
    editorActies.append(opslaan, annuleren)
    editor.append(typeVeld.wrapper, startVeld.wrapper, eindVeld.wrapper, toelichtingVeld.wrapper, editorActies)
    editor.addEventListener("submit", function (event) {
        event.preventDefault()
        pasVerrichtingAan(verrichting, contactID, lijst, editor, opslaan)
    })
    aanpassen.addEventListener("click", function () {
        editor.hidden = !editor.hidden
        if (!editor.hidden) typeVeld.search.focus()
    })

    item.append(rij, editor)
    lijst.appendChild(item)
}

function maakVerrichtingBewerkveld(labelTekst, naam, waarde, type) {
    const wrapper = document.createElement("div")
    const label = document.createElement("label")
    label.className = "form-label mb-1"
    label.textContent = labelTekst
    const input = document.createElement(type === "textarea" ? "textarea" : "input")
    input.className = "form-control form-control-sm"
    input.name = naam
    if (type === "textarea") input.rows = 2
    else input.type = type
    input.value = waarde || ""
    input.required = true
    input.id = "verrichting-" + naam + "-" + Math.random().toString(36).slice(2)
    label.htmlFor = input.id
    wrapper.append(label, input)
    return { wrapper: wrapper, input: input }
}

function maakVerrichtingTypeSelector(huidigeCode) {
    const wrapper = document.createElement("div")
    const label = document.createElement("label")
    label.className = "form-label mb-1"
    label.textContent = "Verrichtingtype"

    const display = document.createElement("div")
    display.className = "form-control-plaintext border rounded px-2 py-2 mb-2"
    const hidden = document.createElement("input")
    hidden.type = "hidden"
    hidden.name = "type"
    hidden.value = huidigeCode || ""
    hidden.id = "verrichtingtype-code-" + Math.random().toString(36).slice(2)

    const search = document.createElement("input")
    search.type = "search"
    search.className = "form-control"
    search.placeholder = "Zoek een SNOMED-procedure"
    const searchID = "verrichtingtype-search-" + Math.random().toString(36).slice(2)
    search.id = searchID
    const searchLabel = document.createElement("label")
    searchLabel.className = "visually-hidden"
    searchLabel.htmlFor = searchID
    searchLabel.textContent = "Zoek een SNOMED-procedure"
    const searchButton = document.createElement("button")
    searchButton.type = "button"
    searchButton.className = "btn btn-outline-secondary"
    searchButton.textContent = "Zoeken"
    const searchGroup = document.createElement("div")
    searchGroup.className = "input-group"
    searchGroup.append(search, searchButton)

    const results = document.createElement("ul")
    results.className = "list-group mt-2"
    searchButton.addEventListener("click", function () {
        zoekNaarSnomedProcedures(search.value, results, hidden, display)
    })
    search.addEventListener("keydown", function (event) {
        if (event.key === "Enter") {
            event.preventDefault()
            zoekNaarSnomedProcedures(search.value, results, hidden, display)
        }
    })

    if (huidigeCode) {
        display.textContent = huidigeCode
        if (/^\d+$/.test(String(huidigeCode))) {
            $.getJSON("/snomed/searchConcept/" + encodeURIComponent(huidigeCode))
                .done(function (concept) {
                    display.textContent = preferredSnomedTerm(concept) || huidigeCode
                })
        }
    } else {
        display.textContent = "Nog geen verrichtingtype geselecteerd"
        display.classList.add("text-muted")
    }

    wrapper.append(label, display, hidden, searchLabel, searchGroup, results)
    return { wrapper: wrapper, search: search }
}

function zoekSnomedVerrichtingType() {
    zoekNaarSnomedProcedures(
        document.getElementById("zoekVerrichtingType").value,
        document.getElementById("snomedVerrichtingTypeResultaten"),
        document.getElementById("inputVerrichtingType"),
        document.getElementById("geselecteerdVerrichtingType")
    )
}

function zoekNaarSnomedProcedures(searchTerm, resultsList, selectedCode, display) {
    const term = searchTerm.trim()
    resultsList.replaceChildren()
    if (term.length < 2) {
        displayAlert("contact_alert", "Vul minstens twee letters in om SNOMED-procedures te zoeken.", "warning")
        return
    }

    $.getJSON("/snomed/procedures", { search: term })
        .done(function (response) {
            const concepts = Array.isArray(response) ? response : (response.items || [])
            const results = concepts.map(function (concept) {
                return {
                    code: concept.conceptId || concept.code,
                    term: preferredSnomedTerm(concept)
                }
            }).filter(function (concept) {
                return concept.code && concept.term
            })

            if (results.length === 0) {
                const empty = document.createElement("li")
                empty.className = "list-group-item text-muted"
                empty.textContent = "Geen SNOMED-procedures gevonden."
                resultsList.appendChild(empty)
                return
            }

            results.forEach(function (concept) {
                const item = document.createElement("li")
                item.className = "list-group-item d-flex justify-content-between align-items-center gap-2"
                const text = document.createElement("span")
                text.textContent = concept.term + " (code: " + concept.code + ")"
                const select = document.createElement("button")
                select.type = "button"
                select.className = "btn btn-sm btn-outline-primary"
                select.textContent = "Kiezen"
                select.addEventListener("click", function () {
                    selectedCode.value = concept.code
                    display.textContent = concept.term
                    display.classList.remove("text-muted")
                    resultsList.replaceChildren()
                })
                item.append(text, select)
                resultsList.appendChild(item)
            })
        })
        .fail(function (xhr) {
            toonContactAPIError(xhr, "SNOMED-procedures konden niet worden doorzocht.")
        })
}

function preferredSnomedTerm(concept) {
    return concept.pt?.term
        || concept.pt
        || concept.preferredTerm
        || concept.fsn?.term
        || concept.fsn
        || concept.descriptions?.find(function (description) {
            return description.active
                && (description.lang === "nl" || description.languageCode === "nl")
        })?.term
}

function pasVerrichtingAan(verrichting, contactID, lijst, editor, opslaanKnop) {
    const wijzigingen = {
        type: editor.elements.namedItem("type").value.trim(),
        startdatum: editor.elements.namedItem("startdatum").value,
        einddatum: editor.elements.namedItem("einddatum").value,
        toelichting: editor.elements.namedItem("toelichting").value.trim()
    }
    opslaanKnop.disabled = true
    $.ajax("/contact/verrichting/" + encodeURIComponent(verrichting.verrichting_id), {
        type: "PUT",
        contentType: "application/json",
        data: JSON.stringify(wijzigingen)
    }).done(function () {
        laadVerrichtingen(contactID, lijst)
    }).fail(function (xhr) {
        opslaanKnop.disabled = false
        toonContactAPIError(xhr, "Verrichting kon niet worden aangepast.")
    })
}

function verwijderVerrichting(verrichting, contactID, lijst, knop) {
    if (!confirm("Weet je zeker dat je deze verrichting wilt verwijderen?")) return
    knop.disabled = true
    $.ajax("/contact/verrichting/" + encodeURIComponent(verrichting.verrichting_id), {
        type: "DELETE"
    }).done(function () {
        laadVerrichtingen(contactID, lijst)
    }).fail(function (xhr) {
        knop.disabled = false
        toonContactAPIError(xhr, "Verrichting kon niet worden verwijderd.")
    })
}


function leesContactFormulier() {
    return {
        datum_tijd: replaceEmptyStrWithNull(document.getElementById("inputDatumTijd").value),
        contact_type: replaceEmptyStrWithNull(document.getElementById("inputContactType").value),
        contact_vorm: replaceEmptyStrWithNull(document.getElementById("inputContactVorm").value),
        aanleiding_contact: replaceEmptyStrWithNull(document.getElementById("inputAanleiding").value),
        toelichting_reden_contact: replaceEmptyStrWithNull(document.getElementById("inputToelichtingReden").value),
        soep_verslag: replaceEmptyStrWithNull(document.getElementById("inputSoep").value),
        patient_persoon_id: parseInt(getContactPatientID())
    }
}


// Knop "Contact opslaan": nieuw toevoegen of bestaand wijzigen
function contactOpslaan() {
    const contact = leesContactFormulier()

    if (!contact.datum_tijd) {
        displayAlert("contact_alert", "Vul een datum en tijd in", "warning")
        return
    }

    const verrichting = leesVerrichtingFormulier()
    if (verrichting) {
        const ontbrekendeVelden = Object.values(verrichting).some(function (waarde) {
            return !waarde
        })
        if (ontbrekendeVelden) {
            displayAlert("contact_alert", "Vul alle verrichtingsvelden in, of laat ze allemaal leeg.", "warning")
            return
        }
        contact.verrichting = verrichting
    }

    let url = "/contact/insert"
    if (geselecteerdContactID !== null) {
        url = "/contact/update"
        contact.contact_id = geselecteerdContactID
    }

    $.ajax({
        url: url,
        type: "POST",
        contentType: "application/json",
        dataType: "json",
        data: JSON.stringify(contact)
    }).done(function (result) {
        const message = verrichting
            ? "Contact " + result.contact_id + " en verrichting " + result.verrichting_id + " opgeslagen!"
            : "Contact opgeslagen!"
        displayAlert("contact_alert", message, "success")
        nieuwContact()
        laadContacten()
    }).fail(function (xhr) {
        displayAlert("contact_alert", xhr.responseText || "Contact kon niet worden opgeslagen", "danger")
    })
}

function leesVerrichtingFormulier() {
    const verrichting = {
        verrichting_toelichting: document.getElementById("inputVerrichtingToelichting").value.trim(),
        verrichting_einddatum: document.getElementById("inputVerrichtingEinddatum").value,
        verrichting_startdatum: document.getElementById("inputVerrichtingStartdatum").value,
        verrichtingtype: document.getElementById("inputVerrichtingType").value.trim()
    }
    return Object.values(verrichting).some(Boolean) ? verrichting : null
}

function wisVerrichtingFormulier() {
    document.getElementById("inputVerrichtingToelichting").value = ""
    document.getElementById("inputVerrichtingEinddatum").value = ""
    document.getElementById("inputVerrichtingStartdatum").value = ""
    document.getElementById("inputVerrichtingType").value = ""
    document.getElementById("zoekVerrichtingType").value = ""
    document.getElementById("snomedVerrichtingTypeResultaten").replaceChildren()
    const typeWeergave = document.getElementById("geselecteerdVerrichtingType")
    typeWeergave.textContent = "Nog geen verrichtingtype geselecteerd"
    typeWeergave.classList.add("text-muted")
}


// Knop "Verwijderen" bij een contact
function verwijderContact(contactID) {
    if (!confirm("Weet je zeker dat je dit contact wilt verwijderen?")) return

    $.ajax({
        url: "/contact/delete/" + encodeURIComponent(contactID),
        type: "DELETE"
    }).done(function () {
        displayAlert("contact_alert", "Contact verwijderd", "success")
        if (geselecteerdContactID === contactID) nieuwContact()
        laadContacten()
    }).fail(function () {
        displayAlert("contact_alert", "Contact kon niet worden verwijderd", "danger")
    })
}


// Knop "Bewerken": zet het contact in het formulier
function bewerkContact(c) {
    geselecteerdContactID = c.contact_id
    wisVerrichtingFormulier()

    // datetime-local verwacht "2026-12-15T10:30", de database geeft "2026-12-15T10:30:00"
    document.getElementById("inputDatumTijd").value = c.datum_tijd ? String(c.datum_tijd).substring(0, 16) : ""
    document.getElementById("inputContactType").value = c.contact_type ? String(c.contact_type).trim() : ""
    document.getElementById("inputContactVorm").value = c.contact_vorm ? String(c.contact_vorm).trim() : ""
    document.getElementById("inputAanleiding").value = c.aanleiding_contact ? String(c.aanleiding_contact).trim() : ""
    document.getElementById("inputToelichtingReden").value = c.toelichting_reden_contact || ""
    document.getElementById("inputSoep").value = c.soep_verslag || ""

    document.getElementById("contactModus").textContent = "Je bewerkt het contact van " + datumTijdNL(c.datum_tijd)
}


// Knop "Nieuw contact": maakt het formulier leeg
function nieuwContact() {
    geselecteerdContactID = null
    wisVerrichtingFormulier()

    document.getElementById("inputDatumTijd").value = ""
    document.getElementById("inputContactType").value = ""
    document.getElementById("inputContactVorm").value = ""
    document.getElementById("inputAanleiding").value = ""
    document.getElementById("inputToelichtingReden").value = ""
    document.getElementById("inputSoep").value = ""

    document.getElementById("contactModus").textContent = "Nieuw contact"
}


// 2026-12-15T10:30:00 -> 15-12-2026 10:30
function datumTijdNL(datumTijd) {
    if (!datumTijd) return ""
    return new Date(datumTijd).toLocaleString("nl-NL", { dateStyle: "short", timeStyle: "short" })
}


// Vult de drie keuzelijsten met de codes uit CONTACT_CODELIJSTEN
function vulContactKeuzelijsten() {
    for (const [id, opties] of Object.entries(CONTACT_CODELIJSTEN)) {
        const select = document.getElementById(id)
        select.innerHTML = ""
        select.add(new Option(select.dataset.placeholder || "Maak een keuze", ""))
        select.options[0].disabled = true
        select.options[0].selected = true
        for (const [code, naam] of Object.entries(opties)) {
            select.add(new Option(naam, code))
        }
    }
}


// Code uit de database (bijv. "185317003") -> naam (bijv. "Telefonisch")
function contactCodeNaarTekst(lijstID, code) {
    if (!code) return ""
    const schoneCode = String(code).trim()
    const lijst = CONTACT_CODELIJSTEN[lijstID]
    if (lijst[schoneCode]) {
        return lijst[schoneCode]
    }
    return schoneCode     // onbekende of oude code: laat de code zelf zien
}
