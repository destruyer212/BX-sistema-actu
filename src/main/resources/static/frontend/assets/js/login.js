function login() {
  const usuario = document.getElementById("usuario").value;
  const clave = document.getElementById("clave").value;

  // Login simulado
  if (usuario === "admin" && clave === "123456") {
    localStorage.setItem("usuario", usuario);
    window.location.href = "../layout/dashboard.html";
  } else {
    document.getElementById("error").classList.remove("d-none");
  }
}
