<!DOCTYPE html>
<html>
<head>
    <title>Markdown to EPUB Converter</title>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <style>
        body {
            font-family: Arial, sans-serif;
            line-height: 1.6;
            max-width: 800px;
            margin: 0 auto;
            padding: 20px;
        }
        h1 {
            color: #333;
            text-align: center;
        }
        form.book-upload {
            background-color: #f9f9f9;
            border: 1px solid #ddd;
            padding: 20px;
            border-radius: 5px;
        }
        label {
            display: block;
            margin-bottom: 10px;
            font-weight: bold;
        }
        input[type="file"] {
            width: 100%;
            padding: 10px;
            margin-bottom: 20px;
            border: 1px solid #ddd;
            border-radius: 3px;
        }
        button {
            padding: 10px 15px;
            border: none;
            border-radius: 3px;
            cursor: pointer;
            font-size: 16px;
        }
        button[type=reset] {
            background-color: #eee;
            color: #111;
        }
        .button-primary {
            background-color: #4CAF50;
            color: white;
        }
        button:hover {
            background-color: #45a049;
        }
        .form-message {
            margin-top: 10px;
            padding: 10px;
            border-radius: 3px;
        }
        .htmx-indicator {
            display: none; 
            margin-left: 10px;
        }
        .htmx-indicator.htmx-request {
            display: block;
        }
        .success-message {
            color: green;
            border: 1px solid green;
            background-color: #e9f9e9;
        }
        .loading-message {
            color: black;
            background-color: yellow;
        }
        .error-message {
            color: red;
            border: 1px solid red;
            background-color: #f9e9e9;
        }
    </style>
    <script src="https://unpkg.com/htmx.org@2.0.4"></script>
</head>
<body>
    <h1>Markdown to EPUB Converter</h1>

    <form hx-post="/convert" 
          hx-encoding="multipart/form-data" 
          hx-target="#form-message" 
          hx-swap="innerHTML"
          hx-indicator="#loading-indicator"
          class="book-upload"> 
        <label for="file">Select a Markdown file to convert to EPUB:</label>
        <input type="file" id="file" name="file" accept=".md, .markdown, text/markdown" required>
        <button class="button-primary" type="submit">Convert to EPUB</button>
        <button type="reset">Reset</button>
        <a href="/" class="btn btn-secondary">Reload Page</a>
    </form>
    <div id="loading-indicator" class="htmx-indicator form-message loading-message">Processing...</div>
    <div id="form-message" class="form-message"></div>

    <hr> 

    <div id="books-list"
         hx-get="/books"
         hx-trigger="load, refreshBooksList from:body"
         hx-swap="innerHTML">
        Fetching Books ...
    </div>

    <footer>
    <div>&copy; 2025 - No one.</div>
    </footer>

</body>
</html>