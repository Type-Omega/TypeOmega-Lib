package com.typeomega.lib.guide.latex;

import guideme.compiler.PageCompiler;
import guideme.compiler.TagCompiler;
import guideme.document.block.LytBlockContainer;
import guideme.document.flow.LytFlowInlineBlock;
import guideme.document.flow.LytFlowParent;
import guideme.libs.mdast.mdx.model.MdxJsxElementFields;
import guideme.libs.mdast.mdx.model.MdxJsxFlowElement;
import guideme.libs.mdast.mdx.model.MdxJsxTextElement;
import guideme.libs.mdast.model.MdAstParent;

import java.util.Set;

/** Compiles {@code <Latex>...</Latex>} and {@code <Latex expr="..." />} in both block and inline flow contexts. */
public final class LatexTagCompiler implements TagCompiler {

    public static final String TAG_NAME = "Latex";

    @Override
    public Set<String> getTagNames() {
        return Set.of(TAG_NAME);
    }

    @Override
    public void compileBlockContext(PageCompiler compiler, LytBlockContainer parent, MdxJsxFlowElement el) {
        String expr = extractExpression(el, el);
        parent.append(new LytLatex(expr, true));
    }

    @Override
    public void compileFlowContext(PageCompiler compiler, LytFlowParent parent, MdxJsxTextElement el) {
        String expr = extractExpression(el, el);
        parent.append(LytFlowInlineBlock.of(new LytLatex(expr, false)));
    }

    private static String extractExpression(MdxJsxElementFields fields, MdAstParent<?> node) {
        String attr = fields.getAttributeString("expr", null);
        if (attr != null && !attr.isBlank()) {
            return attr.trim();
        }
        StringBuilder sb = new StringBuilder();
        node.toText(sb);
        return sb.toString().trim();
    }
}
