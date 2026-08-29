let playbooks = [];
let currentPlaybook = null;

const playbookSelect = document.getElementById("playbook-select");
const playbookDesc = document.getElementById("playbook-desc");
const paramsContainer = document.getElementById("params-container");
const diagnoseBtn = document.getElementById("diagnose-btn");
const resultSection = document.getElementById("result-section");
const conclusionEl = document.getElementById("conclusion");
const stepsContainer = document.getElementById("steps-container");
const durationEl = document.getElementById("duration");

async function loadPlaybooks() {
  const response = await fetch("/api/playbooks");
  playbooks = await response.json();
  playbookSelect.innerHTML =
    '<option value="">请选择问题类型</option>' +
    playbooks
      .map((p) => `<option value="${p.id}">${p.name}</option>`)
      .join("");
}

function renderParams(playbook) {
  paramsContainer.innerHTML = "";
  if (!playbook || !playbook.parameters) return;

  playbook.parameters.forEach((param) => {
    const group = document.createElement("div");
    group.className = "form-group";
    group.innerHTML = `
      <label for="param-${param.name}">${param.label}${param.required ? " *" : ""}</label>
      <input type="text" id="param-${param.name}" name="${param.name}"
        placeholder="${param.placeholder || ""}" ${param.required ? "required" : ""}>
    `;
    paramsContainer.appendChild(group);
  });
}

playbookSelect.addEventListener("change", () => {
  const id = playbookSelect.value;
  currentPlaybook = playbooks.find((p) => p.id === id) || null;
  playbookDesc.textContent = currentPlaybook ? currentPlaybook.description : "";
  renderParams(currentPlaybook);
  diagnoseBtn.disabled = !currentPlaybook;
  resultSection.classList.add("hidden");
});

diagnoseBtn.addEventListener("click", async () => {
  if (!currentPlaybook) return;

  const parameters = {};
  for (const param of currentPlaybook.parameters || []) {
    const input = document.getElementById(`param-${param.name}`);
    if (input) {
      parameters[param.name] = input.value.trim();
    }
  }

  diagnoseBtn.textContent = "排查中...";
  diagnoseBtn.classList.add("loading");

  try {
    const response = await fetch("/api/diagnosis", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        playbookId: currentPlaybook.id,
        parameters,
      }),
    });

    const data = await response.json();
    if (!response.ok) {
      alert(data.error || "排查失败");
      return;
    }

    renderResult(data);
  } catch (err) {
    alert("请求失败: " + err.message);
  } finally {
    diagnoseBtn.textContent = "开始排查";
    diagnoseBtn.classList.remove("loading");
  }
});

function renderResult(result) {
  resultSection.classList.remove("hidden");
  conclusionEl.textContent = result.conclusion;
  durationEl.textContent = `${result.durationMs}ms`;

  stepsContainer.innerHTML = "";
  (result.steps || []).forEach((step) => {
    const card = document.createElement("div");
    card.className = "step-card";

    let statusClass = "success";
    let statusText = `查到 ${step.rowCount || 0} 条`;
    if (!step.executed) {
      statusClass = "skip";
      statusText = step.skipReason || "已跳过";
    } else if (step.error) {
      statusClass = "error";
      statusText = step.error;
    }

    let tableHtml = "";
    if (step.rows && step.rows.length > 0) {
      const keys = Object.keys(step.rows[0]);
      tableHtml = `
        <table>
          <thead><tr>${keys.map((k) => `<th>${k}</th>`).join("")}</tr></thead>
          <tbody>
            ${step.rows
              .map(
                (row) =>
                  `<tr>${keys.map((k) => `<td>${row[k] ?? ""}</td>`).join("")}</tr>`
              )
              .join("")}
          </tbody>
        </table>
      `;
    }

    card.innerHTML = `
      <div class="step-title">
        ${step.stepName}
        <span class="step-status ${statusClass}">${statusText}</span>
        ${step.datasource ? `<span class="hint">数据源: ${step.datasource}</span>` : ""}
      </div>
      ${tableHtml}
    `;
    stepsContainer.appendChild(card);
  });

  resultSection.scrollIntoView({ behavior: "smooth" });
}

loadPlaybooks();
