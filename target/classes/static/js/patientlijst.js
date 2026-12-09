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