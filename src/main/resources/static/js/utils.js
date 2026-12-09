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