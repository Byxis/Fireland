package fr.byxis.fireland.core.persistence;

/**
 * Report that the database could not be read or written.
 */
public class RepositoryException extends RuntimeException
{
    private static final long serialVersionUID = 1L;

    /**
     * Create the exception.
     *
     * @param _message what could not be done
     * @param _cause   the original error
     */
    public RepositoryException(String _message, Throwable _cause)
    {
        super(_message, _cause);
    }
}
