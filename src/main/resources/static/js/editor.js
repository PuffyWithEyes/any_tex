// Инициализация CodeMirror редактора
var editor = CodeMirror(document.getElementById("codeEditor"), {
  mode: "stex",
  theme: "monokai",
  lineNumbers: true,
  lineWrapping: true,
  indentUnit: 4,
  matchBrackets: true,
  autoCloseBrackets: true,
  fsdf: 0,
  extraKeys: {
    "Ctrl-Space": "autocomplete",
    "Ctrl-/": "toggleComment",
    Tab: function (cm) {
      if (cm.somethingSelected()) {
        cm.indentSelection("add");
      } else {
        cm.replaceSelection("    ", "end");
      }
    },
  },
});

editor.setSize(null, "100%");
// Устанавливаем начальное значение из текстовой области
var initialContent = document.getElementById("texCode").value;
editor.setValue(initialContent);

// Переменная для хранения текущего URL PDF
var currentPdfUrl = null;

function saveDocument() {
  document.getElementById("hiddenTitle").value =
    document.getElementById("documentTitle").value;
  document.getElementById("hiddenContent").value = editor.getValue();
  document.getElementById("saveForm").submit();
}

function compileAndPreview() {
  const texCode = editor.getValue();
  const button = event.target;
  const originalText = button.textContent;

  button.textContent = "Компиляция...";
  button.disabled = true;

  // Показываем индикатор загрузки в превью
  document.getElementById("pdfPreview").innerHTML = `
                <div class="loading-preview">
                    <div class="spinner"></div>
                    <p>Компиляция TeX в PDF...</p>
                </div>
            `;

  fetch("/dashboard/compile", {
    method: "POST",
    body: texCode,
    headers: {
      "Content-Type": "text/plain",
    },
  })
    .then((response) => {
      if (!response.ok) {
        throw new Error("Compilation failed");
      }
      return response.blob();
    })
    .then((blob) => {
      // Освобождаем предыдущий URL если он существует
      if (currentPdfUrl) {
        URL.revokeObjectURL(currentPdfUrl);
      }

      // Создаем новый URL для PDF
      currentPdfUrl = URL.createObjectURL(blob);

      // Обновляем превью
      updatePdfPreview(currentPdfUrl);

      // Показываем кнопку скачивания
      document.getElementById("downloadBtn").style.display = "inline-block";
      document.getElementById("previewHint").style.display = "none";

      showMessage("PDF успешно сгенерирован!", "success");
    })
    .catch((error) => {
      console.error("Error:", error);
      document.getElementById("pdfPreview").innerHTML = `
                    <div class="error-preview">
                        <div class="error-icon">❌</div>
                        <p>Компиляция провалена</p>
                        <small>${error.message}</small>
                    </div>
                `;
      showMessage("Неуспешная компиляция: " + error.message, "error");
    })
    .finally(() => {
      button.textContent = originalText;
      button.disabled = false;
    });
}

function updatePdfPreview(pdfUrl) {
  const pdfPreview = document.getElementById("pdfPreview");
  pdfPreview.innerHTML = `
                <iframe src="${pdfUrl}" width="100%" height="100%" style="border: none;"></iframe>
            `;
}

function downloadPdf() {
  if (currentPdfUrl) {
    const a = document.createElement("a");
    a.style.display = "none";
    a.href = currentPdfUrl;
    a.download = "document.pdf";
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
  }
}

function formatCode() {
  // Простая функция форматирования - добавляет отступы для блоков
  let code = editor.getValue();
  // Можно добавить более сложную логику форматирования
  editor.setValue(code);
  showMessage("Код отформатирован", "success");
}

function insertTemplate() {
  const template = `\\documentclass{article}
\\usepackage[utf8]{inputenc}
\\usepackage[russian]{babel}
\\usepackage{amsmath}
\\usepackage{graphicx}

\\title{Ваш документ}
\\author{Раян Гослинг}
\\date{\\today}

\\begin{document}

\\maketitle

\\section{Introduction}
Это что-то

\\section{Content}
Че

\\subsection{Subsection}
Пливчик хд

\\section{Conclusion}
Как-то так

\\end{document}`;

  editor.setValue(template);
  showMessage("Стандартный текст вставлен", "success");
}

function showMessage(message, type) {
  let messageDiv = document.getElementById("message");
  if (!messageDiv) {
    messageDiv = document.createElement("div");
    messageDiv.id = "message";
    document.querySelector(".container").prepend(messageDiv);
  }

  messageDiv.textContent = message;
  messageDiv.className = `message ${type}`;
  messageDiv.style.display = "block";

  setTimeout(() => {
    messageDiv.style.display = "none";
  }, 5000);
}

// Автосохранение каждые 30 секунд
setInterval(() => {
  const title = document.getElementById("documentTitle").value;
  const content = editor.getValue();
  if (title && content) {
    console.log("Auto-saving...");
  }
}, 30000);
