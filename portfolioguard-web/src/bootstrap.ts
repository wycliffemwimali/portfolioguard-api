// Keep the HTML recovery screen visible if the application module cannot load.
void import("./main").catch(() => {
  const message = document.getElementById("startup-message");
  if (message) {
    message.setAttribute("role", "alert");
    message.textContent =
      "PortfolioGuard could not load. Reload the page. If this continues, try a private window to check whether cached files or a browser extension are interfering.";
  }
});
