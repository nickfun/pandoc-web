<#-- filepath: /Users/nfunnell/tmp/md2epub/src/main/resources/com/example/books.ftl -->
<!DOCTYPE html>
<html>
<head>
    <title>Available EPUB Books</title>
    <meta charset="UTF-8">
    <style>
        body { font-family: sans-serif; padding: 20px; }
        ul { list-style: none; padding: 0; }
        li { margin-bottom: 5px; }
        a { text-decoration: none; color: #0066cc; }
        a:hover { text-decoration: underline; }
    </style>
</head>
<body>
    <h1>Available EPUB Books</h1>

    <#-- Check if the filenames list exists and is not empty -->
    <#if filenames?? && filenames?has_content>
        <ul>
            <#-- Loop through each filename in the list -->
            <#list filenames as filename>
                <li><a href="/books/${filename}">${filename}</a></li>
            </#list>
        </ul>
        
        <button class="button" hx-get="/cleanup" hx-swap="none">
            Clean up the books
        </button>
    <#else>
        <p>No EPUB files found.</p>
    </#if>

</body>
</html>