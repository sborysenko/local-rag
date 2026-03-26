const themeToggle = document.getElementById("themeToggle");
const currentTheme = localStorage.getItem("theme") || "dark";

async function loadDocs() {
  const res = await fetch("/api/vector_dbs");
  const data = await res.json();
  const list = document.getElementById("docList");
  list.innerHTML = "";

  data.forEach(db => {
    const card = document.createElement("div");
    card.className = "doc-card";

    const left = document.createElement("div");
    left.innerHTML = `
      <h3>${db.name}</h3>
      <pre class="doc-meta">${JSON.stringify(db.meta, null, 2)}</pre>
    `;

    const right = document.createElement("div");
    const btn = document.createElement("button");
    btn.className = "md-btn danger";
    btn.innerText = "Remove";
    btn.onclick = async () => {
      if (confirm("Remove " + db.name + "?")) {
        await fetch("/api/remove_db/" + db.name, { method: "DELETE" });
        loadDocs();
      }
    };
    right.appendChild(btn);

    card.appendChild(left);
    card.appendChild(right);

    list.appendChild(card);
  });
}

loadDocs();

if (currentTheme === "light") {
  document.body.classList.add("light-theme");
  if (themeToggle) themeToggle.textContent = "☀️";
}