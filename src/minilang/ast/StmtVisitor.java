package minilang.ast;

public interface StmtVisitor<R> {

    R visitLetStmt(LetStmt stmt);

    R visitAssignStmt(AssignStmt stmt);

    R visitPrintStmt(PrintStmt stmt);

    R visitIfStmt(IfStmt stmt);

    R visitWhileStmt(WhileStmt stmt);

    R visitBlockStmt(BlockStmt stmt);
}