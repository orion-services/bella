---
---
import mermaid from 'https://cdn.jsdelivr.net/npm/mermaid@{{ site.mermaid.version }}/dist/mermaid.esm.min.mjs';

const config = {% include mermaid_config.js %};
mermaid.initialize(config);
mermaid.run({
  querySelector: '.language-mermaid',
});
